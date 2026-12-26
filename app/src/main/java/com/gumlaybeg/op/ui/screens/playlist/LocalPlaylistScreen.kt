package com.gumlaybeg.op.ui.screens.playlist

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.gumlaybeg.op.LocalDatabase
import com.gumlaybeg.op.LocalPlayerAwareWindowInsets
import com.gumlaybeg.op.LocalPlayerConnection
import com.gumlaybeg.op.R
import com.gumlaybeg.op.constants.PlaylistEditLockKey
import com.gumlaybeg.op.constants.PlaylistSongSortDescendingKey
import com.gumlaybeg.op.constants.PlaylistSongSortType
import com.gumlaybeg.op.constants.PlaylistSongSortTypeKey
import com.gumlaybeg.op.db.entities.PlaylistSong
import com.gumlaybeg.op.extensions.toMediaItem
import com.gumlaybeg.op.extensions.togglePlayPause
import com.gumlaybeg.op.playback.queues.ListQueue
import com.gumlaybeg.op.ui.component.EmptyPlaceholder
import com.gumlaybeg.op.ui.component.HideOnScrollFAB
import com.gumlaybeg.op.ui.component.LocalMenuState
import com.gumlaybeg.op.ui.component.SongListItem
import com.gumlaybeg.op.ui.component.SortHeader
import com.gumlaybeg.op.ui.component.TextFieldDialog
import com.gumlaybeg.op.ui.menu.PlaylistMenu
import com.gumlaybeg.op.ui.menu.SelectionSongMenu
import com.gumlaybeg.op.ui.menu.SongMenu
import com.gumlaybeg.op.ui.utils.ItemWrapper
import com.gumlaybeg.op.ui.utils.backToMain
import com.gumlaybeg.op.utils.getPlaylistImageUri
import com.gumlaybeg.op.utils.makeTimeString
import com.gumlaybeg.op.utils.rememberEnumPreference
import com.gumlaybeg.op.utils.rememberPreference
import com.gumlaybeg.op.utils.saveCustomPlaylistImage
import com.gumlaybeg.op.viewmodels.LocalPlaylistViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun LocalPlaylistScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: LocalPlaylistViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val coroutineScope = rememberCoroutineScope()

    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val playlist by viewModel.playlist.collectAsState()
    val songs by viewModel.playlistSongs.collectAsState()
    val mutableSongs = remember { mutableStateListOf<PlaylistSong>() }

    LaunchedEffect(songs) {
        mutableSongs.clear()
        mutableSongs.addAll(songs)
    }

    val (sortType, onSortTypeChange) = rememberEnumPreference(
        PlaylistSongSortTypeKey,
        PlaylistSongSortType.CUSTOM,
    )
    val (sortDescending, onSortDescendingChange) = rememberPreference(
        PlaylistSongSortDescendingKey,
        true,
    )
    var locked by rememberPreference(PlaylistEditLockKey, defaultValue = false)

    var showEditNameDialog by rememberSaveable { mutableStateOf(false) }
    var imageVersion by remember { mutableStateOf(0) }
    val customImageUri = remember(playlist?.id, imageVersion) {
        playlist?.id?.let { getPlaylistImageUri(context, it) }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val playlistId = playlist?.id ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            saveCustomPlaylistImage(context, playlistId, uri)
            imageVersion++
        }
    }

    var selection by remember { mutableStateOf(false) }
    val wrappedSongs = remember(songs) {
        mutableStateListOf<ItemWrapper<PlaylistSong>>().apply {
            addAll(songs.map { ItemWrapper(it) })
        }
    }

    var isSearching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf(TextFieldValue()) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isSearching) {
        if (isSearching) focusRequester.requestFocus()
    }

    if (isSearching) {
        BackHandler {
            isSearching = false
            query = TextFieldValue()
        }
    } else if (selection) {
        BackHandler { selection = false }
    }

    if (showEditNameDialog && playlist != null) {
        val current = playlist!!
        TextFieldDialog(
            title = { Text(stringResource(R.string.edit_playlist)) },
            initialTextFieldValue = TextFieldValue(
                text = current.playlist.name,
                selection = TextRange(current.playlist.name.length),
            ),
            onDone = { newName ->
                database.query {
                    update(current.playlist.copy(name = newName))
                }
            },
            onDismiss = { showEditNameDialog = false },
        )
    }

    val lazyListState = rememberLazyListState()
    var dragFromIndex by remember { mutableStateOf<Int?>(null) }
    var dragToIndex by remember { mutableStateOf<Int?>(null) }
    val headerItemsCount = if (isSearching) 0 else 2

    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        if (locked || sortType != PlaylistSongSortType.CUSTOM || isSearching) {
            return@rememberReorderableLazyListState
        }
        val fromIdx = from.index - headerItemsCount
        val toIdx = to.index - headerItemsCount
        if (fromIdx in mutableSongs.indices && toIdx in mutableSongs.indices) {
            if (dragFromIndex == null) dragFromIndex = fromIdx
            dragToIndex = toIdx
            mutableSongs.add(toIdx, mutableSongs.removeAt(fromIdx))
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val filteredSongs = remember(mutableSongs.toList(), query.text) {
        if (query.text.isEmpty()) {
            mutableSongs.toList()
        } else {
            mutableSongs.filter { ps ->
                ps.song.song.title.contains(query.text, ignoreCase = true) ||
                    ps.song.artists.any { it.name.contains(query.text, ignoreCase = true) }
            }
        }
    }

    val totalDuration = remember(mutableSongs.toList()) {
        mutableSongs.sumOf { it.song.song.duration.coerceAtLeast(0) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = lazyListState,
            contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (!isSearching) {
                item(key = "playlist_header") {
                    playlist?.let { pl ->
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
                                    AsyncImage(
                                        model = customImageUri ?: pl.thumbnails.firstOrNull(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(88.dp)
                                            .clip(MaterialTheme.shapes.medium)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                            .clickable {
                                                pickImageLauncher.launch(
                                                    PickVisualMediaRequest(
                                                        ActivityResultContracts.PickVisualMedia.ImageOnly,
                                                    ),
                                                )
                                            },
                                    )

                                    Spacer(Modifier.width(16.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pl.playlist.name,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                pluralStringResource(R.plurals.n_song, pl.songCount, pl.songCount),
                                                if (totalDuration > 0) makeTimeString(totalDuration * 1000L) else null,
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )

                                        Spacer(Modifier.height(8.dp))

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (pl.playlist.isEditable) {
                                                FilledTonalIconButton(
                                                    onClick = { showEditNameDialog = true },
                                                    modifier = Modifier.size(36.dp),
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.edit),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                            FilledTonalIconButton(
                                                onClick = { locked = !locked },
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    painter = painterResource(
                                                        if (locked) R.drawable.lock else R.drawable.lock_open,
                                                    ),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            FilledTonalIconButton(
                                                onClick = {
                                                    menuState.show {
                                                        PlaylistMenu(
                                                            playlist = pl,
                                                            coroutineScope = coroutineScope,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                                modifier = Modifier.size(36.dp),
                                            ) {
                                                Icon(
                                                    painter = painterResource(R.drawable.more_vert),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(16.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Button(
                                        enabled = mutableSongs.isNotEmpty(),
                                        onClick = {
                                            playerConnection.playQueue(
                                                ListQueue(
                                                    title = pl.playlist.name,
                                                    items = mutableSongs.map { it.song.toMediaItem() },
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
                                        enabled = mutableSongs.isNotEmpty(),
                                        onClick = {
                                            playerConnection.playQueue(
                                                ListQueue(
                                                    title = pl.playlist.name,
                                                    items = mutableSongs.shuffled().map { it.song.toMediaItem() },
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
                                    PlaylistSongSortType.CUSTOM -> R.string.sort_by_custom
                                    PlaylistSongSortType.CREATE_DATE -> R.string.sort_by_create_date
                                    PlaylistSongSortType.NAME -> R.string.sort_by_name
                                    PlaylistSongSortType.ARTIST -> R.string.sort_by_artist
                                    PlaylistSongSortType.PLAY_TIME -> R.string.sort_by_play_time
                                }
                            },
                            showDescending = sortType != PlaylistSongSortType.CUSTOM,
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
                    key = { _, ps -> ps.map.id },
                ) { index, ps ->
                    ReorderableItem(
                        state = reorderableState,
                        key = ps.map.id,
                    ) { _ ->
                        val isSelected = selection && (wrappedSongs.find { it.item.map.id == ps.map.id }?.isSelected == true)
                        SongListItem(
                            song = ps.song,
                            isActive = ps.song.id == mediaMetadata?.id,
                            isPlaying = isPlaying,
                            isSelected = isSelected,
                            showInLibraryIcon = true,
                            trailingContent = {
                                if (!locked && sortType == PlaylistSongSortType.CUSTOM && !isSearching && !selection) {
                                    IconButton(
                                        onClick = {},
                                        modifier = Modifier.draggableHandle(
                                            onDragStarted = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDragStopped = {
                                                val from = dragFromIndex
                                                val to = dragToIndex
                                                dragFromIndex = null
                                                dragToIndex = null
                                                if (from != null && to != null && from != to) {
                                                    database.query {
                                                        move(viewModel.playlistId, from, to)
                                                    }
                                                }
                                            },
                                        ),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.drag_handle),
                                            contentDescription = null,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        menuState.show {
                                            SongMenu(
                                                originalSong = ps.song,
                                                navController = navController,
                                                playlistSong = ps,
                                                playlistBrowseId = playlist?.playlist?.browseId,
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
                                            wrappedSongs.find { it.item.map.id == ps.map.id }?.let {
                                                it.isSelected = !it.isSelected
                                            }
                                        } else if (ps.song.id == mediaMetadata?.id) {
                                            playerConnection.togglePlayPause()
                                        } else {
                                            playerConnection.playQueue(
                                                ListQueue(
                                                    title = playlist?.playlist?.name.orEmpty(),
                                                    items = filteredSongs.map { it.song.toMediaItem() },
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
                                            wrappedSongs.find { it.item.map.id == ps.map.id }?.isSelected = true
                                        }
                                    },
                                ),
                        )
                    }
                }
            }
        }

        HideOnScrollFAB(
            visible = mutableSongs.isNotEmpty() && !selection,
            lazyListState = lazyListState,
            icon = R.drawable.shuffle,
            onClick = {
                playerConnection.playQueue(
                    ListQueue(
                        title = playlist?.playlist?.name.orEmpty(),
                        items = mutableSongs.shuffled().map { it.song.toMediaItem() },
                    ),
                )
            },
        )

        TopAppBar(
            title = {
                when {
                    selection -> Text("${wrappedSongs.count { it.isSelected }}")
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
                        Text(playlist?.playlist?.name.orEmpty())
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
                            val selected = wrappedSongs.filter { it.isSelected }.map { it.item }
                            menuState.show {
                                SelectionSongMenu(
                                    songSelection = selected.map { it.song },
                                    onDismiss = menuState::dismiss,
                                    clearAction = { selection = false },
                                    songPosition = selected.map { it.map },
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
