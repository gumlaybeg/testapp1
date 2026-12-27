package com.gumlaybeg.op.utils

import android.net.ConnectivityManager
import androidx.media3.common.PlaybackException
import com.gumlaybeg.op.innertube.NewPipeUtils
import com.gumlaybeg.op.innertube.YouTube
import com.gumlaybeg.op.innertube.models.YouTubeClient
import com.gumlaybeg.op.innertube.models.YouTubeClient.Companion.ANDROID_VR_1_43_32
import com.gumlaybeg.op.innertube.models.YouTubeClient.Companion.ANDROID_VR_NO_AUTH
import com.gumlaybeg.op.innertube.models.YouTubeClient.Companion.IOS
import com.gumlaybeg.op.innertube.models.YouTubeClient.Companion.MOBILE
import com.gumlaybeg.op.innertube.models.YouTubeClient.Companion.TVHTML5_SIMPLY_EMBEDDED_PLAYER
import com.gumlaybeg.op.innertube.models.YouTubeClient.Companion.WEB
import com.gumlaybeg.op.innertube.models.YouTubeClient.Companion.WEB_CREATOR
import com.gumlaybeg.op.innertube.models.YouTubeClient.Companion.WEB_EMBEDDED
import com.gumlaybeg.op.innertube.models.YouTubeClient.Companion.WEB_REMIX
import com.gumlaybeg.op.innertube.models.response.PlayerResponse
import com.gumlaybeg.op.constants.AudioQuality
import okhttp3.OkHttpClient
import timber.log.Timber
import java.util.concurrent.TimeUnit

object YTPlayerUtils {
    private const val logTag = "YTPlayerUtils"

    private val httpClient = OkHttpClient.Builder()
        .proxy(YouTube.proxy)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    /**
     * The main client is used for metadata and initial streams.
     */
    private val MAIN_CLIENT: YouTubeClient = WEB_REMIX

    /**
     * Clients used for fallback streams in case the streams of the main client
     * do not work. Order prioritizes clients that return direct playable URLs
     * without requiring JS signature deciphering or poTokens.
     */
    private val STREAM_FALLBACK_CLIENTS: Array<YouTubeClient> = arrayOf(
        ANDROID_VR_NO_AUTH,
        ANDROID_VR_1_43_32,
        IOS,
        TVHTML5_SIMPLY_EMBEDDED_PLAYER,
        WEB_EMBEDDED,
        WEB,
        WEB_CREATOR,
        MOBILE,
    )

    data class PlaybackData(
        val audioConfig: PlayerResponse.PlayerConfig.AudioConfig?,
        val videoDetails: PlayerResponse.VideoDetails?,
        val format: PlayerResponse.StreamingData.Format,
        val streamUrl: String,
        val streamExpiresInSeconds: Int,
    )

    /**
     * Custom player response intended to use for playback. Metadata like
     * audioConfig and videoDetails prefer [MAIN_CLIENT]. Format & stream can
     * be from [MAIN_CLIENT] or [STREAM_FALLBACK_CLIENTS].
     */
    suspend fun playerResponseForPlayback(
        videoId: String,
        playlistId: String? = null,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
    ): Result<PlaybackData> = runCatching {
        Timber.tag(logTag)
            .d("Fetching player response for videoId: $videoId, playlistId: $playlistId")
        val signatureTimestamp = getSignatureTimestampOrNull(videoId)
        Timber.tag(logTag).d("Signature timestamp: $signatureTimestamp")

        val isLoggedIn = YouTube.cookie != null
        Timber.tag(logTag)
            .d("Session authentication status: ${if (isLoggedIn) "Logged in" else "Not logged in"}")

        Timber.tag(logTag)
            .d("Attempting to get player response using MAIN_CLIENT: ${MAIN_CLIENT.clientName}")
        val mainResult = YouTube.player(videoId, playlistId, MAIN_CLIENT, signatureTimestamp)
        val mainPlayerResponse = mainResult.getOrNull()
        var audioConfig = mainPlayerResponse?.playerConfig?.audioConfig
        var videoDetails = mainPlayerResponse?.videoDetails
        var lastErrorReason: String? = mainPlayerResponse?.playabilityStatus?.reason
        var lastFailure: Throwable? = mainResult.exceptionOrNull()
        var bestFallbackData: PlaybackData? = null

        for (clientIndex in (-1 until STREAM_FALLBACK_CLIENTS.size)) {
            val client = if (clientIndex == -1) MAIN_CLIENT else STREAM_FALLBACK_CLIENTS[clientIndex]

            if (clientIndex != -1 && client.loginRequired && !isLoggedIn) {
                Timber.tag(logTag)
                    .d("Skipping client ${client.clientName} - requires login")
                continue
            }

            val streamPlayerResponse = if (clientIndex == -1) {
                mainPlayerResponse
            } else {
                Timber.tag(logTag)
                    .d("Trying fallback client ${clientIndex + 1}/${STREAM_FALLBACK_CLIENTS.size}: ${client.clientName}")
                YouTube.player(videoId, playlistId, client, signatureTimestamp)
                    .onFailure { err ->
                        Timber.tag(logTag).w(err, "Client ${client.clientName} request failed")
                        lastFailure = err
                    }
                    .getOrNull()
            }

            if (streamPlayerResponse == null) continue

            if (audioConfig == null) audioConfig = streamPlayerResponse.playerConfig?.audioConfig
            if (videoDetails == null) videoDetails = streamPlayerResponse.videoDetails

            val status = streamPlayerResponse.playabilityStatus?.status
            if (status == "OK") {
                Timber.tag(logTag).d("Player response status OK for client: ${client.clientName}")

                val format = findFormat(streamPlayerResponse, audioQuality, connectivityManager)
                if (format == null) {
                    Timber.tag(logTag).d("No suitable format found for client: ${client.clientName}")
                    continue
                }

                val streamUrl = findUrlOrNull(format, videoId) ?: format.url
                if (streamUrl.isNullOrBlank()) {
                    Timber.tag(logTag).d("Stream URL not found for format on client: ${client.clientName}")
                    continue
                }

                val expiresIn = streamPlayerResponse.streamingData?.expiresInSeconds ?: 21540
                val candidate = PlaybackData(
                    audioConfig = audioConfig,
                    videoDetails = videoDetails,
                    format = format,
                    streamUrl = streamUrl,
                    streamExpiresInSeconds = expiresIn,
                )

                if (bestFallbackData == null) {
                    bestFallbackData = candidate
                }

                if (clientIndex == STREAM_FALLBACK_CLIENTS.size - 1 || validateStatus(streamUrl, client.userAgent)) {
                    Timber.tag(logTag).d("Using stream from client: ${client.clientName}")
                    return@runCatching candidate
                } else {
                    Timber.tag(logTag).d("Stream validation failed for client: ${client.clientName}")
                }
            } else {
                val reason = streamPlayerResponse.playabilityStatus?.reason
                if (!reason.isNullOrBlank()) {
                    lastErrorReason = reason
                }
                Timber.tag(logTag)
                    .d("Player response status not OK on ${client.clientName}: $status, reason: $reason")
            }
        }

        if (bestFallbackData != null) {
            Timber.tag(logTag).w("Returning unvalidated fallback stream candidate")
            return@runCatching bestFallbackData
        }

        if (!lastErrorReason.isNullOrBlank()) {
            Timber.tag(logTag).e("Playability status not OK: $lastErrorReason")
            throw PlaybackException(
                lastErrorReason,
                lastFailure,
                PlaybackException.ERROR_CODE_REMOTE_ERROR,
            )
        }

        Timber.tag(logTag).e(lastFailure, "All playback clients failed")
        throw lastFailure ?: Exception("Unable to load audio stream")
    }

    /**
     * Simple player response intended to use for metadata only. Stream URLs of
     * this response might not work so don't use them.
     */
    suspend fun playerResponseForMetadata(
        videoId: String,
        playlistId: String? = null,
    ): Result<PlayerResponse> {
        Timber.tag(logTag)
            .d("Fetching metadata-only player response for videoId: $videoId using MAIN_CLIENT: ${MAIN_CLIENT.clientName}")
        return YouTube.player(videoId, playlistId, client = MAIN_CLIENT)
            .onSuccess { Timber.tag(logTag).d("Successfully fetched metadata") }
            .onFailure { Timber.tag(logTag).e(it, "Failed to fetch metadata") }
    }

    private fun findFormat(
        playerResponse: PlayerResponse,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
    ): PlayerResponse.StreamingData.Format? {
        Timber.tag(logTag)
            .d("Finding format with audioQuality: $audioQuality, network metered: ${connectivityManager.isActiveNetworkMetered}")

        val score: (PlayerResponse.StreamingData.Format) -> Int = { fmt ->
            fmt.bitrate * when (audioQuality) {
                AudioQuality.AUTO -> if (connectivityManager.isActiveNetworkMetered) -1 else 1
                AudioQuality.HIGH -> 1
                AudioQuality.LOW -> -1
            } + (if (fmt.mimeType.startsWith("audio/webm")) 10240 else 0)
        }

        val streamingData = playerResponse.streamingData
        val format = streamingData?.adaptiveFormats
            ?.filter { it.isAudio && (it.url != null || it.signatureCipher != null) }
            ?.maxByOrNull(score)
            ?: streamingData?.formats
                ?.filter { (it.url != null || it.signatureCipher != null) && it.mimeType.startsWith("audio/") }
                ?.maxByOrNull(score)

        if (format != null) {
            Timber.tag(logTag).d("Selected format: ${format.mimeType}, bitrate: ${format.bitrate}")
        } else {
            Timber.tag(logTag).d("No suitable audio format found")
        }

        return format
    }

    /**
     * Checks if the stream url returns a successful status.
     */
    private fun validateStatus(url: String, userAgent: String? = null): Boolean {
        Timber.tag(logTag).d("Validating stream URL status")
        try {
            val headRequest = okhttp3.Request.Builder()
                .head()
                .url(url)
                .apply {
                    if (!userAgent.isNullOrBlank()) {
                        header("User-Agent", userAgent)
                    }
                }
                .build()
            val headCode = httpClient.newCall(headRequest).execute().use { response ->
                if (response.isSuccessful) {
                    Timber.tag(logTag).d("Stream URL HEAD validation succeeded (${response.code})")
                    return true
                }
                response.code
            }

            if (headCode == 403 || headCode == 405 || headCode == 400) {
                val rangeRequest = okhttp3.Request.Builder()
                    .get()
                    .url(url)
                    .header("Range", "bytes=0-0")
                    .apply {
                        if (!userAgent.isNullOrBlank()) {
                            header("User-Agent", userAgent)
                        }
                    }
                    .build()
                httpClient.newCall(rangeRequest).execute().use { response ->
                    val ok = response.isSuccessful || response.code == 206
                    Timber.tag(logTag).d("Stream URL Range validation: $ok (${response.code})")
                    return ok
                }
            }
            Timber.tag(logTag).d("Stream URL validation failed ($headCode)")
        } catch (e: Exception) {
            Timber.tag(logTag).e(e, "Stream URL validation failed with exception")
            reportException(e)
        }
        return false
    }

    /**
     * Wrapper around the [NewPipeUtils.getSignatureTimestamp] function which
     * reports exceptions
     */
    private fun getSignatureTimestampOrNull(
        videoId: String
    ): Int? {
        Timber.tag(logTag).d("Getting signature timestamp for videoId: $videoId")
        return NewPipeUtils.getSignatureTimestamp(videoId)
            .onSuccess { Timber.tag(logTag).d("Signature timestamp obtained: $it") }
            .onFailure {
                Timber.tag(logTag).e(it, "Failed to get signature timestamp")
                reportException(it)
            }
            .getOrNull()
    }

    /**
     * Wrapper around the [NewPipeUtils.getStreamUrl] function which reports
     * exceptions
     */
    private fun findUrlOrNull(
        format: PlayerResponse.StreamingData.Format,
        videoId: String
    ): String? {
        Timber.tag(logTag).d("Finding stream URL for format: ${format.mimeType}, videoId: $videoId")
        return NewPipeUtils.getStreamUrl(format, videoId)
            .onSuccess { Timber.tag(logTag).d("Stream URL obtained successfully") }
            .onFailure {
                Timber.tag(logTag).e(it, "Failed to get stream URL")
                reportException(it)
            }
            .getOrNull()
    }
}