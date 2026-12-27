package com.gumlaybeg.op.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.toShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.gumlaybeg.op.LocalPlayerAwareWindowInsets
import com.gumlaybeg.op.LocalPlayerConnection
import com.gumlaybeg.op.R
import com.gumlaybeg.op.constants.GridThumbnailHeight
import com.gumlaybeg.op.constants.ListItemHeight
import com.gumlaybeg.op.db.entities.Album
import com.gumlaybeg.op.db.entities.Artist
import com.gumlaybeg.op.db.entities.LocalItem
import com.gumlaybeg.op.db.entities.Playlist
import com.gumlaybeg.op.db.entities.Song
import com.gumlaybeg.op.innertube.models.AlbumItem
import com.gumlaybeg.op.innertube.models.ArtistItem
import com.gumlaybeg.op.innertube.models.PlaylistItem
import com.gumlaybeg.op.innertube.models.SongItem
import com.gumlaybeg.op.innertube.models.WatchEndpoint
import com.gumlaybeg.op.innertube.models.YTItem
import com.gumlaybeg.op.models.toMediaMetadata
import com.gumlaybeg.op.playback.queues.YouTubeAlbumRadio
import com.gumlaybeg.op.playback.queues.YouTubeQueue
import com.gumlaybeg.op.ui.component.HideOnScrollFAB
import com.gumlaybeg.op.ui.component.LocalAlbumsGrid
import com.gumlaybeg.op.ui.component.LocalArtistsGrid
import com.gumlaybeg.op.ui.component.LocalMenuState
import com.gumlaybeg.op.ui.component.LocalSongsGrid
import com.gumlaybeg.op.ui.component.NavigationTitle
import com.gumlaybeg.op.ui.component.SongListItem
import com.gumlaybeg.op.ui.component.YouTubeGridItem
import com.gumlaybeg.op.ui.menu.AlbumMenu
import com.gumlaybeg.op.ui.menu.ArtistMenu
import com.gumlaybeg.op.ui.menu.SongMenu
import com.gumlaybeg.op.ui.menu.YouTubeAlbumMenu
import com.gumlaybeg.op.ui.menu.YouTubeArtistMenu
import com.gumlaybeg.op.ui.menu.YouTubePlaylistMenu
import com.gumlaybeg.op.ui.menu.YouTubeSongMenu
import com.gumlaybeg.op.ui.utils.SnapLayoutInfoProvider
import com.gumlaybeg.op.viewmodels.HomeViewModel
import kotlin.math.min
import kotlin.random.Random

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val quickPicks by viewModel.quickPicks.collectAsState()
    val forgottenFavorites by viewModel.forgottenFavorites.collectAsState()
    val keepListening by viewModel.keepListening.collectAsState()
    val similarRecommendations by viewModel.similarRecommendations.collectAsState()
    val accountPlaylists by viewModel.accountPlaylists.collectAsState()
    val homePage by viewModel.homePage.collectAsState()
    val explorePage by viewModel.explorePage.collectAsState()
    val allLocalItems by viewModel.allLocalItems.collectAsState()
    val allYtItems by viewModel.allYtItems.collectAsState()

    val coroutineScope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()
    val quickPicksLazyGridState = rememberLazyGridState()
    val forgottenFavoritesLazyGridState = rememberLazyGridState()

    val openYtItem: (YTItem) -> Unit = { item ->
        when (item) {
            is SongItem -> {
                if (item.id == mediaMetadata?.id) {
                    playerConnection.togglePlayPause()
                } else {
                    playerConnection.playQueue(
                        YouTubeQueue(
                            WatchEndpoint(videoId = item.id),
                            item.toMediaMetadata(),
                        ),
                    )
                }
            }
            is AlbumItem -> navController.navigate("album/${item.browseId}")
            is ArtistItem -> navController.navigate("artist/${item.id}")
            is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
        }
    }

    val openYtMenu: (YTItem) -> Unit = { item ->
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        menuState.show {
            when (item) {
                is SongItem -> YouTubeSongMenu(
                    song = item,
                    navController = navController,
                    onDismiss = menuState::dismiss,
                )
                is AlbumItem -> YouTubeAlbumMenu(
                    albumItem = item,
                    navController = navController,
                    onDismiss = menuState::dismiss,
                )
                is ArtistItem -> YouTubeArtistMenu(
                    artist = item,
                    onDismiss = menuState::dismiss,
                )
                is PlaylistItem -> YouTubePlaylistMenu(
                    playlist = item,
                    coroutineScope = coroutineScope,
                    onDismiss = menuState::dismiss,
                )
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        val horizontalLazyGridItemWidth = maxWidth * 0.85f

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                state = lazyListState,
                contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
                modifier = Modifier.fillMaxSize(),
            ) {
                // Expressive MD3E quick shortcuts row
                item(key = "quick_actions") {
                    val shortcutShape = remember { MaterialShapes.Cookie9Sided }.toShape()
                    val shortcuts = listOf(
                        Triple(R.string.history, R.drawable.history, "history"),
                        Triple(R.string.stats, R.drawable.trending_up, "stats"),
                        Triple(R.string.new_release_albums, R.drawable.music_note, "new_release"),
                        Triple(R.string.mood_and_genres, R.drawable.mood, "mood_and_genres"),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.windowInsetsPadding(
                            WindowInsets.systemBars.only(WindowInsetsSides.Horizontal),
                        ),
                    ) {
                        items(shortcuts.size) { index ->
                            val (labelRes, iconRes, route) = shortcuts[index]
                            val badgeColor = when (index % 3) {
                                0 -> MaterialTheme.colorScheme.primaryContainer
                                1 -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.tertiaryContainer
                            }
                            val badgeContent = when (index % 3) {
                                0 -> MaterialTheme.colorScheme.onPrimaryContainer
                                1 -> MaterialTheme.colorScheme.onSecondaryContainer
                                else -> MaterialTheme.colorScheme.onTertiaryContainer
                            }
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable { navController.navigate(route) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(shortcutShape)
                                            .background(badgeColor),
                                    ) {
                                        Icon(
                                            painter = painterResource(iconRes),
                                            contentDescription = null,
                                            tint = badgeContent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick Picks
                quickPicks?.takeIf { it.isNotEmpty() }?.let { picks ->
                    item(key = "quick_picks_header") {
                        NavigationTitle(title = stringResource(R.string.quick_picks))
                    }
                    item(key = "quick_picks_grid") {
                        val snapLayoutInfoProvider = remember(quickPicksLazyGridState) {
                            SnapLayoutInfoProvider(
                                lazyGridState = quickPicksLazyGridState,
                                positionInLayout = { layoutSize, itemSize ->
                                    (layoutSize / 2f - itemSize / 2f)
                                },
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                        ) {
                        LazyHorizontalGrid(
                            state = quickPicksLazyGridState,
                            rows = GridCells.Fixed(4),
                            flingBehavior = rememberSnapFlingBehavior(snapLayoutInfoProvider),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ListItemHeight * 4 + 12.dp),
                        ) {
                            items(
                                items = picks,
                                key = { it.id },
                            ) { song ->
                                SongListItem(
                                    song = song,
                                    isActive = song.id == mediaMetadata?.id,
                                    isPlaying = isPlaying,
                                    trailingContent = {
                                        IconButton(
                                            onClick = {
                                                menuState.show {
                                                    SongMenu(
                                                        originalSong = song,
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
                                        .width(horizontalLazyGridItemWidth)
                                        .combinedClickable(
                                            onClick = {
                                                if (song.id == mediaMetadata?.id) {
                                                    playerConnection.togglePlayPause()
                                                } else {
                                                    playerConnection.playQueue(
                                                        YouTubeQueue(
                                                            WatchEndpoint(videoId = song.id),
                                                            song.toMediaMetadata(),
                                                        ),
                                                    )
                                                }
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    SongMenu(
                                                        originalSong = song,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        ),
                                )
                            }
                        }
                        }
                    }
                }

                // Keep Listening
                keepListening?.takeIf { it.isNotEmpty() }?.let { items ->
                    item(key = "keep_listening_header") {
                        NavigationTitle(title = stringResource(R.string.keep_listening))
                    }
                    item(key = "keep_listening_grid") {
                        val rows = if (items.size > 6) 2 else 1
                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(rows),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((GridThumbnailHeight + 60.dp) * rows),
                        ) {
                            items(items = items) { item ->
                                val itemModifier = Modifier
                                    .width(GridThumbnailHeight + 16.dp)
                                    .combinedClickable(
                                        onClick = {
                                            when (item) {
                                                is Song -> {
                                                    if (item.id == mediaMetadata?.id) {
                                                        playerConnection.togglePlayPause()
                                                    } else {
                                                        playerConnection.playQueue(
                                                            YouTubeQueue(
                                                                WatchEndpoint(videoId = item.id),
                                                                item.toMediaMetadata(),
                                                            ),
                                                        )
                                                    }
                                                }
                                                is Album -> navController.navigate("album/${item.id}")
                                                is Artist -> navController.navigate("artist/${item.id}")
                                                is Playlist -> navController.navigate("local_playlist/${item.id}")
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            menuState.show {
                                                when (item) {
                                                    is Song -> SongMenu(
                                                        originalSong = item,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                    is Album -> AlbumMenu(
                                                        originalAlbum = item,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                    is Artist -> ArtistMenu(
                                                        originalArtist = item,
                                                        coroutineScope = coroutineScope,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                    else -> menuState.dismiss()
                                                }
                                            }
                                        },
                                    )

                                when (item) {
                                    is Song -> LocalSongsGrid(
                                        title = item.song.title,
                                        subtitle = item.artists.joinToString { it.name },
                                        thumbnailUrl = item.song.thumbnailUrl,
                                        isActive = item.id == mediaMetadata?.id,
                                        isPlaying = isPlaying,
                                        modifier = itemModifier,
                                    )
                                    is Album -> LocalAlbumsGrid(
                                        title = item.album.title,
                                        subtitle = item.artists.joinToString { it.name },
                                        thumbnailUrl = item.album.thumbnailUrl,
                                        isActive = item.id == mediaMetadata?.album?.id,
                                        isPlaying = isPlaying,
                                        modifier = itemModifier,
                                    )
                                    is Artist -> LocalArtistsGrid(
                                        title = item.artist.name,
                                        subtitle = "",
                                        thumbnailUrl = item.artist.thumbnailUrl,
                                        modifier = itemModifier,
                                    )
                                    is Playlist -> LocalAlbumsGrid(
                                        title = item.playlist.name,
                                        subtitle = "",
                                        thumbnailUrl = item.thumbnails.firstOrNull(),
                                        modifier = itemModifier,
                                    )
                                }
                            }
                        }
                    }
                }

                // Account Playlists
                accountPlaylists?.takeIf { it.isNotEmpty() }?.let { playlists ->
                    item(key = "account_playlists_header") {
                        NavigationTitle(
                            title = stringResource(R.string.playlists),
                            onClick = { navController.navigate("account") },
                        )
                    }
                    item(key = "account_playlists_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            items(
                                items = playlists,
                                key = { it.id },
                            ) { playlist ->
                                YouTubeGridItem(
                                    item = playlist,
                                    coroutineScope = coroutineScope,
                                    modifier = Modifier.combinedClickable(
                                        onClick = { openYtItem(playlist) },
                                        onLongClick = { openYtMenu(playlist) },
                                    ),
                                )
                            }
                        }
                    }
                }

                // Forgotten Favorites
                forgottenFavorites?.takeIf { it.isNotEmpty() }?.let { songs ->
                    item(key = "forgotten_favorites_header") {
                        NavigationTitle(title = stringResource(R.string.forgotten_favorites))
                    }
                    item(key = "forgotten_favorites_grid") {
                        val rows = min(4, songs.size)
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                        ) {
                            LazyHorizontalGrid(
                                state = forgottenFavoritesLazyGridState,
                                rows = GridCells.Fixed(rows),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(ListItemHeight * rows + 12.dp),
                            ) {
                                items(
                                    items = songs,
                                    key = { it.id },
                                ) { song ->
                                    SongListItem(
                                        song = song,
                                        isActive = song.id == mediaMetadata?.id,
                                        isPlaying = isPlaying,
                                        modifier = Modifier
                                            .width(horizontalLazyGridItemWidth)
                                            .combinedClickable(
                                                onClick = {
                                                    if (song.id == mediaMetadata?.id) {
                                                        playerConnection.togglePlayPause()
                                                    } else {
                                                        playerConnection.playQueue(
                                                            YouTubeQueue(
                                                                WatchEndpoint(videoId = song.id),
                                                                song.toMediaMetadata(),
                                                            ),
                                                        )
                                                    }
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    menuState.show {
                                                        SongMenu(
                                                            originalSong = song,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }

                // Similar Recommendations
                similarRecommendations?.forEach { recommendation ->
                    item(key = "similar_header_${recommendation.title.id}") {
                        NavigationTitle(
                            label = stringResource(R.string.similar_to),
                            title = recommendation.title.title,
                            thumbnail = {
                                val shape = if (recommendation.title is Artist) CircleShape else RoundedCornerShape(8.dp)
                                AsyncImage(
                                    model = recommendation.title.thumbnailUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(shape),
                                )
                            },
                            onClick = {
                                when (val ref = recommendation.title) {
                                    is Artist -> navController.navigate("artist/${ref.id}")
                                    is Album -> navController.navigate("album/${ref.id}")
                                    is Song -> playerConnection.playQueue(
                                        YouTubeQueue(
                                            WatchEndpoint(videoId = ref.id),
                                            ref.toMediaMetadata(),
                                        ),
                                    )
                                    is Playlist -> navController.navigate("local_playlist/${ref.id}")
                                }
                            },
                        )
                    }
                    item(key = "similar_row_${recommendation.title.id}") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            items(items = recommendation.items) { ytItem ->
                                YouTubeGridItem(
                                    item = ytItem,
                                    isActive = when (ytItem) {
                                        is SongItem -> ytItem.id == mediaMetadata?.id
                                        is AlbumItem -> ytItem.browseId == mediaMetadata?.album?.id
                                        else -> false
                                    },
                                    isPlaying = isPlaying,
                                    coroutineScope = coroutineScope,
                                    modifier = Modifier.combinedClickable(
                                        onClick = { openYtItem(ytItem) },
                                        onLongClick = { openYtMenu(ytItem) },
                                    ),
                                )
                            }
                        }
                    }
                }

                // HomePage sections
                homePage?.sections?.forEachIndexed { idx, section ->
                    item(key = "home_section_header_${idx}_${section.title}") {
                        NavigationTitle(
                            title = section.title,
                            label = section.label,
                            thumbnail = section.thumbnail?.let { thumb ->
                                {
                                    AsyncImage(
                                        model = thumb,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape),
                                    )
                                }
                            },
                            onClick = section.endpoint?.let { endpoint ->
                                {
                                    navController.navigate(
                                        "youtube_browse/${endpoint.browseId}?params=${endpoint.params}",
                                    )
                                }
                            },
                        )
                    }
                    item(key = "home_section_row_${idx}_${section.title}") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            items(items = section.items) { ytItem ->
                                YouTubeGridItem(
                                    item = ytItem,
                                    isActive = when (ytItem) {
                                        is SongItem -> ytItem.id == mediaMetadata?.id
                                        is AlbumItem -> ytItem.browseId == mediaMetadata?.album?.id
                                        else -> false
                                    },
                                    isPlaying = isPlaying,
                                    coroutineScope = coroutineScope,
                                    modifier = Modifier.combinedClickable(
                                        onClick = { openYtItem(ytItem) },
                                        onLongClick = { openYtMenu(ytItem) },
                                    ),
                                )
                            }
                        }
                    }
                }

                // Explore new releases
                explorePage?.newReleaseAlbums?.takeIf { it.isNotEmpty() }?.let { albums ->
                    item(key = "new_releases_header") {
                        NavigationTitle(
                            title = stringResource(R.string.new_release_albums),
                            onClick = { navController.navigate("new_release") },
                        )
                    }
                    item(key = "new_releases_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            items(items = albums) { album ->
                                YouTubeGridItem(
                                    item = album,
                                    isActive = album.browseId == mediaMetadata?.album?.id,
                                    isPlaying = isPlaying,
                                    coroutineScope = coroutineScope,
                                    modifier = Modifier.combinedClickable(
                                        onClick = { openYtItem(album) },
                                        onLongClick = { openYtMenu(album) },
                                    ),
                                )
                            }
                        }
                    }
                }

                // Expressive loading state
                if (isLoading && homePage == null) {
                    item(key = "home_loading") {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                        ) {
                            LoadingIndicator(modifier = Modifier.size(56.dp))
                        }
                    }
                }
            }
        }

        HideOnScrollFAB(
            visible = allLocalItems.isNotEmpty() || allYtItems.isNotEmpty(),
            lazyListState = lazyListState,
            icon = R.drawable.casino,
            onClick = {
                val localPool = allLocalItems
                val ytPool = allYtItems
                val useLocal = localPool.isNotEmpty() && (ytPool.isEmpty() || Random.nextBoolean())
                if (useLocal) {
                    when (val picked: LocalItem = localPool.random()) {
                        is Song -> playerConnection.playQueue(
                            YouTubeQueue(
                                WatchEndpoint(videoId = picked.id),
                                picked.toMediaMetadata(),
                            ),
                        )
                        is Album -> navController.navigate("album/${picked.id}")
                        is Artist -> navController.navigate("artist/${picked.id}")
                        is Playlist -> navController.navigate("local_playlist/${picked.id}")
                    }
                } else if (ytPool.isNotEmpty()) {
                    when (val picked = ytPool.random()) {
                        is SongItem -> playerConnection.playQueue(
                            YouTubeQueue(
                                WatchEndpoint(videoId = picked.id),
                                picked.toMediaMetadata(),
                            ),
                        )
                        is AlbumItem -> playerConnection.playQueue(YouTubeAlbumRadio(picked.playlistId))
                        is PlaylistItem -> picked.playEndpoint?.let { ep ->
                            playerConnection.playQueue(YouTubeQueue(ep))
                        }
                        is ArtistItem -> picked.radioEndpoint?.let { ep ->
                            playerConnection.playQueue(YouTubeQueue(ep))
                        }
                    }
                }
            },
        )
    }
}
