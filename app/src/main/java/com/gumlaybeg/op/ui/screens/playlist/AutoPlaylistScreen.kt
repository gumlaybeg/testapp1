package com.gumlaybeg.op.ui.screens.playlist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import com.gumlaybeg.op.LocalDownloadUtil
import com.gumlaybeg.op.LocalPlayerAwareWindowInsets
import com.gumlaybeg.op.LocalPlayerConnection
import com.gumlaybeg.op.R
import com.gumlaybeg.op.constants.SongSortDescendingKey
import com.gumlaybeg.op.constants.SongSortType
import com.gumlaybeg.op.constants.SongSortTypeKey
import com.gumlaybeg.op.constants.YtmSyncKey
import com.gumlaybeg.op.db.entities.Song
import com.gumlaybeg.op.extensions.toMediaItem
import com.gumlaybeg.op.extensions.togglePlayPause
import com.gumlaybeg.op.playback.ExoDownloadService
import com.gumlaybeg.op.playback.queues.ListQueue
import com.gumlaybeg.op.ui.component.EmptyPlaceholder
import com.gumlaybeg.op.ui.component.HideOnScrollFAB
import com.gumlaybeg.op.ui.component.LocalMenuState
import com.gumlaybeg.op.ui.component.SongListItem
import com.gumlaybeg.op.ui.component.SortHeader
import com.gumlaybeg.op.ui.menu.SelectionSongMenu
import com.gumlaybeg.op.ui.menu.SongMenu
import com.gumlaybeg.op.ui.utils.ItemWrapper
import com.gumlaybeg.op.ui.utils.backToMain
import com.gumlaybeg.op.utils.makeTimeString
import com.gumlaybeg.op.utils.rememberEnumPreference
import com.gumlaybeg.op.utils.rememberPreference
import com.gumlaybeg.op.viewmodels.AutoPlaylistViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun AutoPlaylistScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: AutoPlaylistViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val songs by viewModel.likedSongs.collectAsState()
    val downloads by LocalDownloadUtil.current.downloads.collectAsState()

    val (sortType, onSortTypeChange) = rememberEnumPreference(SongSortTypeKey, SongSortType.CREATE_DATE)
    val (sortDescending, onSortDescendingChange) = rememberPreference(SongSortDescendingKey, true)
    val (ytmSync) = rememberPreference(YtmSyncKey, true)

    val playlistTitle = when (viewModel.playlist) {
        "liked" -> stringResource(R.string.liked_songs)
        "downloaded" -> stringResource(R.string.offline)
        else -> stringResource(R.string.playlists)
    }

    LaunchedEffect(Unit) {
        if (ytmSync && viewModel.playlist == "liked") {
            withContext(Dispatchers.IO) {
                viewModel.syncLikedSongs()
            }
        }
    }

    val wrappedSongs = remember(songs) {
        mutableStateListOf<ItemWrapper<Song>>().apply {
            addAll(songs.map { ItemWrapper(it) })
        }
    }
    var selection by remember { mutableStateOf(false) }
    var isSearching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf(TextFieldValue()) }
    val focusRequester = remember { FocusRequester() }
    val lazyListState = rememberLazyListState()

    LaunchedEffect(isSearching) {
        if (isSearching) {
            focusRequester.requestFocus()
        }
    }

    if (isSearching) {
        BackHandler {
            isSearching = false
            query = TextFieldValue()
        }
    } else if (selection) {
        BackHandler {
            selection = false
        }
    }

    val filteredSongs = remember(wrappedSongs.toList(), query.text) {
        if (query.text.isEmpty()) {
            wrappedSongs.toList()
        } else {
            wrappedSongs.filter { wrapper ->
                wrapper.item.song.title.contains(query.text, ignoreCase = true) ||
                    wrapper.item.artists.any { it.name.contains(query.text, ignoreCase = true) }
            }
        }
    }

    val totalDuration = remember(songs) {
        songs.sumOf { it.song.duration.coerceAtLeast(0) }
    }

    var downloadState by remember { mutableIntStateOf(Download.STATE_STOPPED) }
    LaunchedEffect(songs, downloads) {
        downloadState = when {
            songs.isEmpty() -> Download.STATE_STOPPED
            songs.all { downloads[it.id]?.state == Download.STATE_COMPLETED } -> Download.STATE_COMPLETED
            songs.any {
                downloads[it.id]?.state == Download.STATE_QUEUED ||
                    downloads[it.id]?.state == Download.STATE_DOWNLOADING
            } -> Download.STATE_DOWNLOADING
            else -> Download.STATE_STOPPED
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = lazyListState,
            contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (!isSearching) {
                item(key = "header_card") {
                    ElevatedCard(
                        shape = MaterialTheme.shapes.extraLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(64.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            if (viewModel.playlist == "liked") {
                                                R.drawable.favorite
                                            } else {
                                                R.drawable.offline
                                            },
                                        ),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlistTitle,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            pluralStringResource(R.plurals.n_song, songs.size, songs.size),
                                            if (totalDuration > 0) makeTimeString(totalDuration * 1000L) else null,
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        when (downloadState) {
                                            Download.STATE_COMPLETED, Download.STATE_DOWNLOADING -> {
                                                songs.forEach { song ->
                                                    DownloadService.sendRemoveDownload(
                                                        context,
                                                        ExoDownloadService::class.java,
                                                        song.id,
                                                        false,
                                                    )
                                                }
                                            }
                                            else -> {
                                                songs.forEach { song ->
                                                    val req = DownloadRequest
                                                        .Builder(song.id, song.id.toUri())
                                                        .setCustomCacheKey(song.id)
                                                        .setData(song.song.title.toByteArray())
                                                        .build()
                                                    DownloadService.sendAddDownload(
                                                        context,
                                                        ExoDownloadService::class.java,
                                                        req,
                                                        false,
                                                    )
                                                }
                                            }
                                        }
                                    },
                                ) {
                                    when (downloadState) {
                                        Download.STATE_COMPLETED -> Icon(
                                            painter = painterResource(R.drawable.offline),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                        Download.STATE_DOWNLOADING -> CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        else -> Icon(
                                            painter = painterResource(R.drawable.download),
                                            contentDescription = null,
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Button(
                                    enabled = songs.isNotEmpty(),
                                    onClick = {
                                        playerConnection.playQueue(
                                            ListQueue(
                                                title = playlistTitle,
                                                items = songs.map { it.toMediaItem() },
                                            ),
                                        )
                                    },
                                    shape = MaterialTheme.shapes.large,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.play),
                                        contentDescription = null,
                                        modifier = Modifier.size(ButtonDefaults.IconSize),
                                    )
                                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                    Text(stringResource(R.string.play))
                                }

                                FilledTonalButton(
                                    enabled = songs.isNotEmpty(),
                                    onClick = {
                                        playerConnection.playQueue(
                                            ListQueue(
                                                title = playlistTitle,
                                                items = songs.shuffled().map { it.toMediaItem() },
                                            ),
                                        )
                                    },
                                    shape = MaterialTheme.shapes.large,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.shuffle),
                                        contentDescription = null,
                                        modifier = Modifier.size(ButtonDefaults.IconSize),
                                    )
                                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                    Text(stringResource(R.string.shuffle))
                                }
                            }
                        }
                    }
                }

                item(key = "sort_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        SortHeader(
                            sortType = sortType,
                            sortDescending = sortDescending,
                            onSortTypeChange = onSortTypeChange,
                            onSortDescendingChange = onSortDescendingChange,
                            sortTypeText = { type ->
                                when (type) {
                                    SongSortType.CREATE_DATE -> R.string.sort_by_create_date
                                    SongSortType.NAME -> R.string.sort_by_name
                                    SongSortType.ARTIST -> R.string.sort_by_artist
                                    SongSortType.PLAY_TIME -> R.string.sort_by_play_time
                                }
                            },
                        )
                    }
                }
            }

            if (filteredSongs.isEmpty()) {
                item(key = "empty") {
                    EmptyPlaceholder(
                        icon = R.drawable.music_note,
                        text = stringResource(R.string.playlist_is_empty),
                    )
                }
            } else {
                itemsIndexed(
                    items = filteredSongs,
                    key = { _, wrapper -> wrapper.item.id },
                ) { index, songWrapper ->
                    SongListItem(
                        song = songWrapper.item,
                        isActive = songWrapper.item.id == mediaMetadata?.id,
                        isPlaying = isPlaying,
                        isSelected = selection && songWrapper.isSelected,
                        showInLibraryIcon = true,
                        trailingContent = {
                            IconButton(
                                onClick = {
                                    menuState.show {
                                        SongMenu(
                                            originalSong = songWrapper.item,
                                            navController = navController,
                                            onDismiss = menuState::dismiss,
                                        )
                                    }
                                },
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.more_vert),
                                    contentDescription = null,
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    if (selection) {
                                        songWrapper.isSelected = !songWrapper.isSelected
                                    } else if (songWrapper.item.id == mediaMetadata?.id) {
                                        playerConnection.togglePlayPause()
                                    } else {
                                        playerConnection.playQueue(
                                            ListQueue(
                                                title = playlistTitle,
                                                items = filteredSongs.map { it.item.toMediaItem() },
                                                startIndex = index,
                                            ),
                                        )
                                    }
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (!selection) {
                                        selection = true
                                        wrappedSongs.forEach { it.isSelected = false }
                                        songWrapper.isSelected = true
                                    }
                                },
                            ),
                    )
                }
            }
        }

        HideOnScrollFAB(
            visible = songs.isNotEmpty() && !selection,
            lazyListState = lazyListState,
            icon = R.drawable.shuffle,
            onClick = {
                playerConnection.playQueue(
                    ListQueue(
                        title = playlistTitle,
                        items = songs.shuffled().map { it.toMediaItem() },
                    ),
                )
            },
        )

        TopAppBar(
            title = {
                when {
                    selection -> {
                        val selectedCount = wrappedSongs.count { it.isSelected }
                        Text("$selectedCount")
                    }
                    isSearching -> {
                        TextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.search),
                                    style = MaterialTheme.typography.titleLarge,
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )
                    }
                    scrollBehavior.state.overlappedFraction > 0.5f -> {
                        Text(playlistTitle)
                    }
                }
            },
            navigationIcon = {
                com.gumlaybeg.op.ui.component.IconButton(
                    onClick = {
                        when {
                            isSearching -> {
                                isSearching = false
                                query = TextFieldValue()
                                focusManager.clearFocus()
                            }
                            selection -> selection = false
                            else -> navController.navigateUp()
                        }
                    },
                    onLongClick = {
                        if (!isSearching && !selection) navController.backToMain()
                    },
                ) {
                    Icon(
                        painter = painterResource(
                            if (selection) R.drawable.close else R.drawable.arrow_back,
                        ),
                        contentDescription = null,
                    )
                }
            },
            actions = {
                if (selection) {
                    val allSelected = wrappedSongs.all { it.isSelected }
                    IconButton(
                        onClick = {
                            val target = !allSelected
                            wrappedSongs.forEach { it.isSelected = target }
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.select_all),
                            contentDescription = null,
                        )
                    }
                    IconButton(
                        onClick = {
                            menuState.show {
                                SelectionSongMenu(
                                    songSelection = wrappedSongs.filter { it.isSelected }.map { it.item },
                                    onDismiss = menuState::dismiss,
                                    clearAction = { selection = false },
                                )
                            }
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.more_vert),
                            contentDescription = null,
                        )
                    }
                } else if (!isSearching) {
                    IconButton(onClick = { isSearching = true }) {
                        Icon(
                            painter = painterResource(R.drawable.search),
                            contentDescription = null,
                        )
                    }
                }
            },
            scrollBehavior = scrollBehavior,
        )
    }
}
