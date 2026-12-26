package com.gumlaybeg.op.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.database.SQLException
import android.media.audiofx.AudioEffect
import android.media.audiofx.LoudnessEnhancer
import android.net.ConnectivityManager
import android.os.Binder
import android.os.Build
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Player.EVENT_POSITION_DISCONTINUITY
import androidx.media3.common.Player.EVENT_TIMELINE_CHANGED
import androidx.media3.common.Player.REPEAT_MODE_ALL
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.media3.common.Player.STATE_IDLE
import androidx.media3.common.Timeline
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.analytics.PlaybackStats
import androidx.media3.exoplayer.analytics.PlaybackStatsListener
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.SilenceSkippingAudioProcessor
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaController
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.gumlaybeg.op.MainActivity
import com.gumlaybeg.op.R
import com.gumlaybeg.op.constants.AudioNormalizationKey
import com.gumlaybeg.op.constants.AudioQuality
import com.gumlaybeg.op.constants.AudioQualityKey
import com.gumlaybeg.op.constants.DiscordTokenKey
import com.gumlaybeg.op.constants.EnableDiscordRPCKey
import com.gumlaybeg.op.constants.HideExplicitKey
import com.gumlaybeg.op.constants.MediaSessionConstants.CommandToggleLibrary
import com.gumlaybeg.op.constants.MediaSessionConstants.CommandToggleLike
import com.gumlaybeg.op.constants.MediaSessionConstants.CommandToggleRepeatMode
import com.gumlaybeg.op.constants.MediaSessionConstants.CommandToggleShuffle
import com.gumlaybeg.op.constants.PauseListenHistoryKey
import com.gumlaybeg.op.constants.PersistentQueueKey
import com.gumlaybeg.op.constants.SkipSilenceKey
import com.gumlaybeg.op.constants.StopMusicOnTaskClearKey
import com.gumlaybeg.op.db.MusicDatabase
import com.gumlaybeg.op.db.entities.Event
import com.gumlaybeg.op.db.entities.FormatEntity
import com.gumlaybeg.op.db.entities.LyricsEntity
import com.gumlaybeg.op.db.entities.RelatedSongMap
import com.gumlaybeg.op.di.DownloadCache
import com.gumlaybeg.op.di.PlayerCache
import com.gumlaybeg.op.extensions.currentMetadata
import com.gumlaybeg.op.extensions.findNextMediaItemById
import com.gumlaybeg.op.extensions.mediaItems
import com.gumlaybeg.op.extensions.metadata
import com.gumlaybeg.op.extensions.toMediaItem
import com.gumlaybeg.op.innertube.YouTube
import com.gumlaybeg.op.innertube.models.SongItem
import com.gumlaybeg.op.innertube.models.WatchEndpoint
import com.gumlaybeg.op.lyrics.LyricsHelper
import com.gumlaybeg.op.models.MediaMetadata
import com.gumlaybeg.op.models.PersistQueue
import com.gumlaybeg.op.models.toMediaMetadata
import com.gumlaybeg.op.playback.queues.EmptyQueue
import com.gumlaybeg.op.playback.queues.ListQueue
import com.gumlaybeg.op.playback.queues.Queue
import com.gumlaybeg.op.playback.queues.YouTubeQueue
import com.gumlaybeg.op.playback.queues.filterExplicit
import com.gumlaybeg.op.utils.CoilBitmapLoader
import com.gumlaybeg.op.utils.DiscordRPC
import com.gumlaybeg.op.utils.NetworkConnectivityObserver
import com.gumlaybeg.op.utils.SyncUtils
import com.gumlaybeg.op.utils.YTPlayerUtils
import com.gumlaybeg.op.utils.dataStore
import com.gumlaybeg.op.utils.enumPreference
import com.gumlaybeg.op.utils.get
import com.gumlaybeg.op.utils.reportException
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import timber.log.Timber
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.LocalDateTime
import javax.inject.Inject
import kotlin.math.min
import kotlin.math.pow

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@AndroidEntryPoint
class MusicService :
    MediaLibraryService(),
    Player.Listener,
    PlaybackStatsListener.Callback {

    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var lyricsHelper: LyricsHelper

    @Inject
    lateinit var syncUtils: SyncUtils

    @Inject
    lateinit var mediaLibrarySessionCallback: MediaLibrarySessionCallback

    @Inject
    @PlayerCache
    lateinit var playerCache: SimpleCache

    @Inject
    @DownloadCache
    lateinit var downloadCache: SimpleCache

    private val binder = MusicBinder()
    private val scope = CoroutineScope(Dispatchers.Main) + Job()

    lateinit var player: ExoPlayer
    private lateinit var mediaSession: MediaLibrarySession

    private lateinit var connectivityManager: ConnectivityManager
    private lateinit var connectivityObserver: NetworkConnectivityObserver
    val waitingForNetworkConnection = MutableStateFlow(false)

    private val audioQuality by enumPreference(this, AudioQualityKey, AudioQuality.AUTO)

    private var currentQueue: Queue = EmptyQueue
    var queueTitle: String? = null

    val currentMediaMetadata = MutableStateFlow<MediaMetadata?>(null)
    private val currentSong = currentMediaMetadata
        .flatMapLatest { mediaMetadata ->
            database.song(mediaMetadata?.id)
        }.stateIn(scope, SharingStarted.Lazily, null)
    private val currentFormat = currentMediaMetadata
        .flatMapLatest { mediaMetadata ->
            database.format(mediaMetadata?.id)
        }

    val playerVolume = MutableStateFlow(1f)
    lateinit var sleepTimer: SleepTimer

    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var discordRpc: DiscordRPC? = null
    private var discordUpdateJob: Job? = null

    private val songUrlCache = HashMap<String, Pair<String, Long>>()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider(this, { NOTIFICATION_ID }, CHANNEL_ID, R.string.music_player)
                .apply {
                    setSmallIcon(R.drawable.opentune_monochrome)
                },
        )

        connectivityManager = getSystemService()!!
        connectivityObserver = NetworkConnectivityObserver(this)

        player = ExoPlayer
            .Builder(this)
            .setMediaSourceFactory(createMediaSourceFactory())
            .setRenderersFactory(createRenderersFactory())
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setAudioAttributes(
                AudioAttributes
                    .Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            .setSeekBackIncrementMs(5000)
            .setSeekForwardIncrementMs(5000)
            .build()
            .apply {
                addListener(this@MusicService)
                sleepTimer = SleepTimer(scope, this)
                addListener(sleepTimer)
                addAnalyticsListener(PlaybackStatsListener(false, this@MusicService))
            }

        mediaLibrarySessionCallback.apply {
            toggleLike = ::toggleLike
            toggleLibrary = ::toggleLibrary
        }

        mediaSession = MediaLibrarySession
            .Builder(this, player, mediaLibrarySessionCallback)
            .setSessionActivity(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .setBitmapLoader(CoilBitmapLoader(this, scope))
            .build()

        player.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                if (events.containsAny(
                        Player.EVENT_PLAYBACK_STATE_CHANGED,
                        Player.EVENT_PLAY_WHEN_READY_CHANGED,
                        Player.EVENT_IS_PLAYING_CHANGED,
                        Player.EVENT_MEDIA_ITEM_TRANSITION,
                    )
                ) {
                    updateNotification()
                }
            }
        })

        val sessionToken = SessionToken(this, ComponentName(this, MusicService::class.java))
        val controllerFuture = MediaController.Builder(this, sessionToken).buildAsync()
        controllerFuture.addListener({
            runCatching { controllerFuture.get() }.onFailure { reportException(it) }
        }, MoreExecutors.directExecutor())

        scope.launch {
            dataStore.data
                .map { it[SkipSilenceKey] ?: false }
                .distinctUntilChanged()
                .collect {
                    player.skipSilenceEnabled = it
                }
        }

        scope.launch {
            combine(
                currentFormat,
                dataStore.data.map { it[AudioNormalizationKey] ?: true }.distinctUntilChanged(),
            ) { format, normalizeAudio ->
                format to normalizeAudio
            }.collect { (format, normalizeAudio) ->
                setupLoudnessEnhancer(format, normalizeAudio)
            }
        }

        scope.launch {
            playerVolume.collect { volume ->
                player.volume = volume
            }
        }

        scope.launch {
            currentSong.distinctUntilChangedBy { it?.song?.liked }.collect {
                updateNotification()
            }
        }

        scope.launch {
            currentMediaMetadata.collect { mediaMetadata ->
                updateDiscordRPC()
                if (mediaMetadata != null) {
                    withContext(Dispatchers.IO) {
                        if (database.lyrics(mediaMetadata.id).first() == null) {
                            val lyrics = lyricsHelper.getLyrics(mediaMetadata)
                            database.query {
                                upsert(LyricsEntity(mediaMetadata.id, lyrics))
                            }
                        }
                    }
                }
            }
        }

        scope.launch {
            combine(
                dataStore.data.map { it[EnableDiscordRPCKey] ?: true }.distinctUntilChanged(),
                dataStore.data.map { it[DiscordTokenKey] ?: "" }.distinctUntilChanged(),
            ) { enabled, token ->
                enabled to token
            }.collect { (enabled, token) ->
                discordRpc?.closeRPC()
                discordRpc = if (enabled && token.isNotBlank()) DiscordRPC(this@MusicService, token) else null
                updateDiscordRPC()
            }
        }

        scope.launch {
            currentMediaMetadata.debounce(1000).collect {
                saveQueueToDisk()
            }
        }

        if (dataStore[PersistentQueueKey] == true) {
            restoreQueueFromDisk()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService<NotificationManager>() ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.music_player),
                NotificationManager.IMPORTANCE_LOW,
            )
            nm.createNotificationChannel(channel)
        }
    }

    private fun setupLoudnessEnhancer(format: FormatEntity?, normalizeAudio: Boolean) {
        try {
            if (loudnessEnhancer == null && player.audioSessionId != AudioEffect.ERROR) {
                loudnessEnhancer = LoudnessEnhancer(player.audioSessionId)
            }
            loudnessEnhancer?.apply {
                if (normalizeAudio && format?.loudnessDb != null) {
                    val targetGain = (-format.loudnessDb * 100).toInt().coerceIn(-3000, 1500)
                    setTargetGain(targetGain)
                    enabled = true
                } else {
                    enabled = false
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to setup loudness enhancer")
        }
    }

    private fun createRenderersFactory() =
        object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ) = DefaultAudioSink
                .Builder(this@MusicService)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setAudioProcessorChain(
                    DefaultAudioSink.DefaultAudioProcessorChain(
                        emptyArray(),
                        SilenceSkippingAudioProcessor(2_000_000, 0.01f, 2_000_000, 0, 256),
                        SonicAudioProcessor(),
                    ),
                ).build()
        }

    private fun createCacheDataSource(): CacheDataSource.Factory =
        CacheDataSource
            .Factory()
            .setCache(downloadCache)
            .setUpstreamDataSourceFactory(
                CacheDataSource
                    .Factory()
                    .setCache(playerCache)
                    .setUpstreamDataSourceFactory(
                        DefaultDataSource.Factory(
                            this,
                            OkHttpDataSource.Factory(
                                OkHttpClient
                                    .Builder()
                                    .proxy(YouTube.proxy)
                                    .build(),
                            ),
                        ),
                    ),
            )
            .setCacheWriteDataSinkFactory(null)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    private fun createDataSourceFactory(): DataSource.Factory {
        val songUrlDataSource =
            ResolvingDataSource.Factory(createCacheDataSource()) { dataSpec ->
                val mediaId = dataSpec.key ?: error("No media id")

                if (downloadCache.isCached(mediaId, dataSpec.position, if (dataSpec.length >= 0) dataSpec.length else 1) ||
                    playerCache.isCached(mediaId, dataSpec.position, CHUNK_LENGTH)
                ) {
                    return@Factory dataSpec
                }

                songUrlCache[mediaId]?.takeIf { it.second > System.currentTimeMillis() }?.let {
                    return@Factory dataSpec.withUri(it.first.toUri())
                }

                val playbackData = runBlocking(Dispatchers.IO) {
                    YTPlayerUtils.playerResponseForPlayback(
                        videoId = mediaId,
                        audioQuality = audioQuality,
                        connectivityManager = connectivityManager,
                    )
                }.getOrElse { throwable ->
                    when (throwable) {
                        is PlaybackException -> throw throwable
                        is ConnectException, is UnknownHostException -> {
                            throw PlaybackException(
                                getString(R.string.error_no_internet),
                                throwable,
                                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                            )
                        }
                        is SocketTimeoutException -> {
                            throw PlaybackException(
                                getString(R.string.error_timeout),
                                throwable,
                                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                            )
                        }
                        else -> {
                            throw PlaybackException(
                                throwable.message ?: getString(R.string.error_unknown),
                                throwable,
                                ERROR_CODE_NO_STREAM,
                            )
                        }
                    }
                }

                val format = playbackData.format
                database.query {
                    upsert(
                        FormatEntity(
                            id = mediaId,
                            itag = format.itag,
                            mimeType = format.mimeType.split(";")[0],
                            codecs = format.mimeType.split("codecs=").getOrNull(1)?.removeSurrounding("\"").orEmpty(),
                            bitrate = format.bitrate,
                            sampleRate = format.audioSampleRate,
                            contentLength = format.contentLength ?: 0L,
                            loudnessDb = playbackData.audioConfig?.loudnessDb,
                            playbackUrl = playbackData.streamUrl,
                        ),
                    )
                }

                val streamUrl = playbackData.streamUrl
                songUrlCache[mediaId] =
                    streamUrl to (System.currentTimeMillis() + playbackData.streamExpiresInSeconds * 1000L)
                dataSpec.withUri(streamUrl.toUri()).subrange(dataSpec.uriPositionOffset, CHUNK_LENGTH)
            }

        return songUrlDataSource
    }

    private fun createMediaSourceFactory() = DefaultMediaSourceFactory(createDataSourceFactory())

    private fun updateNotification() {
        mediaSession.setCustomLayout(
            listOf(
                CommandButton
                    .Builder()
                    .setDisplayName(
                        getString(
                            if (currentSong.value?.song?.liked == true) R.string.action_remove_like
                            else R.string.action_like,
                        ),
                    )
                    .setIconResId(
                        if (currentSong.value?.song?.liked == true) R.drawable.favorite
                        else R.drawable.favorite_border,
                    )
                    .setSessionCommand(CommandToggleLike)
                    .build(),
                CommandButton
                    .Builder()
                    .setDisplayName(
                        getString(
                            when (player.repeatMode) {
                                REPEAT_MODE_OFF -> R.string.repeat_mode_off
                                REPEAT_MODE_ONE -> R.string.repeat_mode_one
                                REPEAT_MODE_ALL -> R.string.repeat_mode_all
                                else -> R.string.repeat_mode_off
                            },
                        ),
                    )
                    .setIconResId(
                        when (player.repeatMode) {
                            REPEAT_MODE_OFF -> R.drawable.repeat
                            REPEAT_MODE_ONE -> R.drawable.repeat_one
                            REPEAT_MODE_ALL -> R.drawable.repeat
                            else -> R.drawable.repeat
                        },
                    )
                    .setSessionCommand(CommandToggleRepeatMode)
                    .build(),
                CommandButton
                    .Builder()
                    .setDisplayName(getString(R.string.shuffle))
                    .setIconResId(if (player.shuffleModeEnabled) R.drawable.shuffle_on else R.drawable.shuffle)
                    .setSessionCommand(CommandToggleShuffle)
                    .build(),
            ),
        )
    }

    private fun updateDiscordRPC() {
        discordUpdateJob?.cancel()
        val rpc = discordRpc ?: return
        val song = currentSong.value ?: return
        discordUpdateJob = scope.launch(Dispatchers.IO) {
            if (player.isPlaying) {
                rpc.updateSong(song, player.currentPosition, player.playbackParameters.speed)
            } else {
                rpc.closeRPC()
            }
        }
    }

    fun playQueue(queue: Queue, playWhenReady: Boolean = true) {
        currentQueue = queue
        queueTitle = null
        player.shuffleModeEnabled = false
        if (queue.preloadItem != null) {
            player.setMediaItem(queue.preloadItem!!.toMediaItem())
            player.prepare()
            player.playWhenReady = playWhenReady
        }

        scope.launch {
            try {
                val initialStatus = withContext(Dispatchers.IO) {
                    queue.getInitialStatus()
                }.filterExplicit(dataStore.get(HideExplicitKey, false))

                if (queue.preloadItem != null && player.playbackState == STATE_IDLE) return@launch
                if (initialStatus.title != null) {
                    queueTitle = initialStatus.title
                }
                val items = initialStatus.items
                if (items.isEmpty()) return@launch

                if (queue.preloadItem != null) {
                    val preloadIndex = items.indexOfFirst { it.mediaId == queue.preloadItem?.id }
                    if (preloadIndex != -1) {
                        player.addMediaItems(0, items.subList(0, preloadIndex))
                        if (preloadIndex + 1 < items.size) {
                            player.addMediaItems(items.subList(preloadIndex + 1, items.size))
                        }
                    } else {
                        player.setMediaItems(items, initialStatus.mediaItemIndex, initialStatus.position)
                    }
                } else {
                    player.setMediaItems(items, initialStatus.mediaItemIndex, initialStatus.position)
                }
                player.prepare()
                player.playWhenReady = playWhenReady
            } catch (e: Exception) {
                reportException(e)
            }
        }
    }

    fun playNext(items: List<MediaItem>) {
        player.addMediaItems(
            if (player.mediaItemCount == 0) 0 else player.currentMediaItemIndex + 1,
            items,
        )
        player.prepare()
    }

    fun addToQueue(items: List<MediaItem>) {
        player.addMediaItems(items)
        player.prepare()
    }

    fun toggleLibrary() {
        database.query {
            currentSong.value?.let {
                update(it.song.toggleLibrary())
            }
        }
    }

    fun toggleLike() {
        database.query {
            currentSong.value?.let {
                update(it.song.toggleLike())
            }
        }
    }

    private fun saveQueueToDisk() {
        if (dataStore[PersistentQueueKey] != true) return
        val items = player.mediaItems.mapNotNull { it.metadata }
        if (items.isEmpty()) return
        val persistQueue = PersistQueue(
            title = queueTitle,
            items = items,
            mediaItemIndex = player.currentMediaItemIndex,
            position = player.currentPosition,
        )
        runCatching {
            ObjectOutputStream(filesDir.resolve(PERSISTENT_QUEUE_FILE).outputStream()).use {
                it.writeObject(persistQueue)
            }
        }.onFailure {
            reportException(it)
        }
    }

    private fun restoreQueueFromDisk() {
        val file = filesDir.resolve(PERSISTENT_QUEUE_FILE)
        if (!file.exists()) return
        runCatching {
            val persistQueue = ObjectInputStream(file.inputStream()).use {
                it.readObject() as PersistQueue
            }
            if (persistQueue.items.isNotEmpty()) {
                playQueue(
                    ListQueue(
                        title = persistQueue.title,
                        items = persistQueue.items.map { it.toMediaItem() },
                        startIndex = persistQueue.mediaItemIndex,
                        position = persistQueue.position,
                    ),
                    playWhenReady = false,
                )
            }
        }.onFailure {
            reportException(it)
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        currentMediaMetadata.value = mediaItem?.metadata
        if (dataStore[PauseListenHistoryKey] != true && mediaItem != null) {
            scope.launch(Dispatchers.IO) {
                mediaItem.metadata?.let { meta ->
                    database.query {
                        insert(meta)
                    }
                }
            }
        }

        if (player.nextMediaItemIndex == C.INDEX_UNSET && currentQueue.hasNextPage()) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val items = currentQueue.nextPage().filterExplicit(dataStore.get(HideExplicitKey, false))
                    withContext(Dispatchers.Main) {
                        player.addMediaItems(items)
                    }
                }
            }
        }
    }

    override fun onPlaybackStatsReady(
        eventTime: AnalyticsListener.EventTime,
        playbackStats: PlaybackStats,
    ) {
        val mediaItem = eventTime.timeline.getWindow(eventTime.windowIndex, Timeline.Window()).mediaItem
        if (playbackStats.totalPlayTimeMs >= 30000 && dataStore[PauseListenHistoryKey] != true) {
            database.query {
                incrementTotalPlayTime(mediaItem.mediaId, playbackStats.totalPlayTimeMs)
                incrementPlayCount(mediaItem.mediaId)
                try {
                    insert(
                        Event(
                            songId = mediaItem.mediaId,
                            timestamp = LocalDateTime.now(),
                            playTime = playbackStats.totalPlayTimeMs,
                        ),
                    )
                } catch (_: SQLException) {
                }
            }
        }
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (events.containsAny(EVENT_POSITION_DISCONTINUITY, EVENT_TIMELINE_CHANGED)) {
            currentMediaMetadata.value = player.currentMetadata
        }
    }

    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        updateNotification()
        if (shuffleModeEnabled) {
            val shuffledIndices = IntArray(player.mediaItemCount) { it }
            shuffledIndices.shuffle()
            shuffledIndices.find { it == player.currentMediaItemIndex }
            player.setShuffleOrder(DefaultShuffleOrder(shuffledIndices, System.currentTimeMillis()))
        }
    }

    override fun onRepeatModeChanged(repeatMode: Int) {
        updateNotification()
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_READY) {
            waitingForNetworkConnection.value = false
        }
        updateDiscordRPC()
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        updateDiscordRPC()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (dataStore[StopMusicOnTaskClearKey] == true) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        saveQueueToDisk()
        discordRpc?.closeRPC()
        loudnessEnhancer?.release()
        player.removeListener(this)
        player.removeListener(sleepTimer)
        player.release()
        mediaSession.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = super.onBind(intent) ?: binder

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession = mediaSession

    inner class MusicBinder : Binder() {
        val service: MusicService
            get() = this@MusicService
    }

    companion object {
        const val ROOT = "root"
        const val SONG = "song"
        const val ARTIST = "artist"
        const val ALBUM = "album"
        const val PLAYLIST = "playlist"

        const val CHANNEL_ID = "music_channel_01"
        const val NOTIFICATION_ID = 888
        const val ERROR_CODE_NO_STREAM = 1000001
        const val CHUNK_LENGTH = 512 * 1024L
        const val PERSISTENT_QUEUE_FILE = "persistent_queue.data"
    }
}
