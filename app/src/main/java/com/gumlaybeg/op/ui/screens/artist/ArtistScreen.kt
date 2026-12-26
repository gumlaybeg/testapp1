package com.gumlaybeg.op.ui.screens.artist

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.gumlaybeg.op.LocalDatabase
import com.gumlaybeg.op.LocalPlayerAwareWindowInsets
import com.gumlaybeg.op.LocalPlayerConnection
import com.gumlaybeg.op.R
import com.gumlaybeg.op.db.entities.ArtistEntity
import com.gumlaybeg.op.innertube.models.AlbumItem
import com.gumlaybeg.op.innertube.models.ArtistItem
import com.gumlaybeg.op.innertube.models.PlaylistItem
import com.gumlaybeg.op.innertube.models.SongItem
import com.gumlaybeg.op.innertube.models.WatchEndpoint
import com.gumlaybeg.op.models.toMediaMetadata
import com.gumlaybeg.op.playback.queues.YouTubeQueue
import com.gumlaybeg.op.ui.component.LocalMenuState
import com.gumlaybeg.op.ui.component.NavigationTitle
import com.gumlaybeg.op.ui.component.SongListItem
import com.gumlaybeg.op.ui.component.YouTubeGridItem
import com.gumlaybeg.op.ui.component.YouTubeListItem
import com.gumlaybeg.op.ui.component.shimmer.ListItemPlaceHolder
import com.gumlaybeg.op.ui.component.shimmer.ShimmerHost
import com.gumlaybeg.op.ui.menu.SongMenu
import com.gumlaybeg.op.ui.menu.YouTubeAlbumMenu
import com.gumlaybeg.op.ui.menu.YouTubeArtistMenu
import com.gumlaybeg.op.ui.menu.YouTubePlaylistMenu
import com.gumlaybeg.op.ui.menu.YouTubeSongMenu
import com.gumlaybeg.op.ui.utils.backToMain
import com.gumlaybeg.op.ui.utils.fadingEdge
import com.gumlaybeg.op.viewmodels.ArtistViewModel
import java.time.LocalDateTime

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun ArtistScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: ArtistViewModel = hiltViewModel(),
) {
    val database = LocalDatabase.current
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    val artistPage = viewModel.artistPage
    val libraryArtist by viewModel.libraryArtist.collectAsState()
    val librarySongs by viewModel.librarySongs.collectAsState()

    val lazyListState = rememberLazyListState()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(
                bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding(),
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (artistPage == null && librarySongs.isEmpty()) {
                item {
                    ShimmerHost {
                        Spacer(Modifier.height(220.dp))
                        repeat(6) {
                            ListItemPlaceHolder()
                        }
                    }
                }
            } else {
                item(key = "artist_header") {
                    val bannerUrl = artistPage?.artist?.thumbnail ?: libraryArtist?.artist?.thumbnailUrl
                    val artistName = artistPage?.artist?.title ?: libraryArtist?.artist?.name.orEmpty()

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.4f),
                        ) {
                            AsyncImage(
                                model = bannerUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .fadingEdge(bottom = 120.dp),
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                                MaterialTheme.colorScheme.surface,
                                            ),
                                        ),
                                    ),
                            )

                            Text(
                                text = artistName,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            artistPage?.artist?.radioEndpoint?.let { radioEndpoint ->
                                Button(
                                    onClick = {
                                        playerConnection.playQueue(YouTubeQueue(radioEndpoint))
                                    },
                                    shape = MaterialTheme.shapes.large,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.radio),
                                        contentDescription = null,
                                        modifier = Modifier.size(ButtonDefaults.IconSize),
                                    )
                                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                                    Text(stringResource(R.string.start_radio))
                                }
                            }

                            artistPage?.artist?.shuffleEndpoint?.let { shuffleEndpoint ->
                                FilledTonalButton(
                                    onClick = {
                                        playerConnection.playQueue(YouTubeQueue(shuffleEndpoint))
                                    },
                                    shape = MaterialTheme.shapes.large,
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

                            Spacer(Modifier.weight(1f))

                            val isBookmarked = libraryArtist?.artist?.bookmarkedAt != null
                            if (isBookmarked) {
                                OutlinedButton(
                                    onClick = {
                                        libraryArtist?.artist?.let { entity ->
                                            database.transaction {
                                                update(entity.toggleLike())
                                            }
                                        }
                                    },
                                    shape = MaterialTheme.shapes.large,
                                ) {
                                    Text(stringResource(R.string.subscribed))
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = {
                                        val existing = libraryArtist?.artist
                                        database.transaction {
                                            if (existing != null) {
                                                update(existing.toggleLike())
                                            } else if (artistPage != null) {
                                                insert(
                                                    ArtistEntity(
                                                        id = artistPage.artist.id,
                                                        name = artistPage.artist.title,
                                                        thumbnailUrl = artistPage.artist.thumbnail,
                                                        bookmarkedAt = LocalDateTime.now(),
                                                    ).toggleLike(),
                                                )
                                            }
                                        }
                                    },
                                    shape = MaterialTheme.shapes.large,
                                ) {
                                    Text(stringResource(R.string.subscribe))
                                }
                            }
                        }
                    }
                }

                if (librarySongs.isNotEmpty()) {
                    item(key = "library_songs_header") {
                        NavigationTitle(
                            title = stringResource(R.string.songs),
                            onClick = {
                                navController.navigate("artist/${viewModel.artistId}/songs")
                            },
                        )
                    }
                    items(
                        items = librarySongs,
                        key = { "lib_${it.id}" },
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
                                .fillMaxWidth()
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

                artistPage?.sections?.forEachIndexed { sectionIndex, section ->
                    item(key = "section_header_${sectionIndex}_${section.title}") {
                        NavigationTitle(
                            title = section.title,
                            onClick = section.moreEndpoint?.let { ep ->
                                {
                                    navController.navigate(
                                        "artist/${viewModel.artistId}/items?browseId=${ep.browseId}?params=${ep.params}",
                                    )
                                }
                            },
                        )
                    }

                    if (section.items.all { it is SongItem }) {
                        items(
                            items = section.items.filterIsInstance<SongItem>(),
                            key = { "sec_${sectionIndex}_${it.id}" },
                        ) { song ->
                            YouTubeListItem(
                                item = song,
                                isActive = song.id == mediaMetadata?.id,
                                isPlaying = isPlaying,
                                trailingContent = {
                                    IconButton(
                                        onClick = {
                                            menuState.show {
                                                YouTubeSongMenu(
                                                    song = song,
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
                                            if (song.id == mediaMetadata?.id) {
                                                playerConnection.togglePlayPause()
                                            } else {
                                                playerConnection.playQueue(
                                                    YouTubeQueue(
                                                        song.endpoint ?: WatchEndpoint(videoId = song.id),
                                                        song.toMediaMetadata(),
                                                    ),
                                                )
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            menuState.show {
                                                YouTubeSongMenu(
                                                    song = song,
                                                    navController = navController,
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        },
                                    ),
                            )
                        }
                    } else {
                        item(key = "section_row_${sectionIndex}_${section.title}") {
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
                                            onClick = {
                                                when (ytItem) {
                                                    is SongItem -> playerConnection.playQueue(
                                                        YouTubeQueue(
                                                            ytItem.endpoint ?: WatchEndpoint(videoId = ytItem.id),
                                                            ytItem.toMediaMetadata(),
                                                        ),
                                                    )
                                                    is AlbumItem -> navController.navigate("album/${ytItem.browseId}")
                                                    is ArtistItem -> navController.navigate("artist/${ytItem.id}")
                                                    is PlaylistItem -> navController.navigate("online_playlist/${ytItem.id}")
                                                }
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    when (ytItem) {
                                                        is SongItem -> YouTubeSongMenu(
                                                            song = ytItem,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                        is AlbumItem -> YouTubeAlbumMenu(
                                                            albumItem = ytItem,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                        is ArtistItem -> YouTubeArtistMenu(
                                                            artist = ytItem,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                        is PlaylistItem -> YouTubePlaylistMenu(
                                                            playlist = ytItem,
                                                            coroutineScope = coroutineScope,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                }
                                            },
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                artistPage?.description?.takeIf { it.isNotBlank() }?.let { description ->
                    item(key = "artist_description") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(16.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.about),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        TopAppBar(
            title = {
                if (scrollBehavior.state.overlappedFraction > 0.5f) {
                    Text(
                        text = artistPage?.artist?.title ?: libraryArtist?.artist?.name.orEmpty(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            navigationIcon = {
                com.gumlaybeg.op.ui.component.IconButton(
                    onClick = navController::navigateUp,
                    onLongClick = navController::backToMain,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.arrow_back),
                        contentDescription = null,
                    )
                }
            },
            actions = {
                artistPage?.artist?.let { artist ->
                    FilledTonalIconButton(
                        onClick = {
                            menuState.show {
                                YouTubeArtistMenu(
                                    artist = artist,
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
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
            scrollBehavior = scrollBehavior,
        )
    }
}
