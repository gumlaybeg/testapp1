package com.gumlaybeg.op.ui.screens.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.gumlaybeg.op.LocalPlayerAwareWindowInsets
import com.gumlaybeg.op.LocalPlayerConnection
import com.gumlaybeg.op.R
import com.gumlaybeg.op.constants.AlbumViewTypeKey
import com.gumlaybeg.op.constants.CONTENT_TYPE_ALBUM
import com.gumlaybeg.op.constants.CONTENT_TYPE_ARTIST
import com.gumlaybeg.op.constants.CONTENT_TYPE_HEADER
import com.gumlaybeg.op.constants.CONTENT_TYPE_PLAYLIST
import com.gumlaybeg.op.constants.GridItemSize
import com.gumlaybeg.op.constants.GridItemsSizeKey
import com.gumlaybeg.op.constants.GridThumbnailHeight
import com.gumlaybeg.op.constants.LibraryViewType
import com.gumlaybeg.op.constants.ListThumbnailSize
import com.gumlaybeg.op.constants.MixSortDescendingKey
import com.gumlaybeg.op.constants.MixSortType
import com.gumlaybeg.op.constants.MixSortTypeKey
import com.gumlaybeg.op.constants.SmallGridThumbnailHeight
import com.gumlaybeg.op.db.entities.Album
import com.gumlaybeg.op.db.entities.Artist
import com.gumlaybeg.op.db.entities.Playlist
import com.gumlaybeg.op.extensions.reversed
import com.gumlaybeg.op.ui.component.LibraryAlbumGridItem
import com.gumlaybeg.op.ui.component.LibraryAlbumListItem
import com.gumlaybeg.op.ui.component.LibraryArtistGridItem
import com.gumlaybeg.op.ui.component.LibraryArtistListItem
import com.gumlaybeg.op.ui.component.LibraryPlaylistGridItem
import com.gumlaybeg.op.ui.component.LibraryPlaylistListItem
import com.gumlaybeg.op.ui.component.ListItem
import com.gumlaybeg.op.ui.component.LocalMenuState
import com.gumlaybeg.op.ui.component.SortHeader
import com.gumlaybeg.op.utils.rememberEnumPreference
import com.gumlaybeg.op.utils.rememberPreference
import com.gumlaybeg.op.viewmodels.LibraryMixViewModel
import java.text.Collator
import java.time.ZoneOffset
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryMixScreen(
    navController: NavController,
    filterContent: @Composable () -> Unit,
    viewModel: LibraryMixViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    var viewType by rememberEnumPreference(AlbumViewTypeKey, LibraryViewType.GRID)
    val (sortType, onSortTypeChange) = rememberEnumPreference(
        MixSortTypeKey,
        MixSortType.CREATE_DATE,
    )
    val (sortDescending, onSortDescendingChange) = rememberPreference(MixSortDescendingKey, true)
    val gridItemSize by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)

    val artists by viewModel.artists.collectAsState()
    val albums by viewModel.albums.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val topSize by viewModel.topValue.collectAsState(initial = "50")

    val coroutineScope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()
    val lazyGridState = rememberLazyGridState()

    val allItems = remember(artists, albums, playlists, sortType, sortDescending) {
        val collator = Collator.getInstance(Locale.getDefault())
        collator.strength = Collator.PRIMARY
        val combined = artists + albums + playlists
        when (sortType) {
            MixSortType.CREATE_DATE -> combined.sortedBy { item ->
                when (item) {
                    is Artist -> item.artist.bookmarkedAt?.toEpochSecond(ZoneOffset.UTC) ?: 0L
                    is Album -> item.album.bookmarkedAt?.toEpochSecond(ZoneOffset.UTC) ?: 0L
                    is Playlist -> item.playlist.createdAt?.toEpochSecond(ZoneOffset.UTC) ?: 0L
                    else -> 0L
                }
            }
            MixSortType.NAME -> combined.sortedWith(compareBy(collator) { it.title })
            MixSortType.LAST_UPDATED -> combined.sortedBy { item ->
                when (item) {
                    is Artist -> item.artist.lastUpdateTime.toEpochSecond(ZoneOffset.UTC)
                    is Album -> item.album.lastUpdateTime.toEpochSecond(ZoneOffset.UTC)
                    is Playlist -> (item.playlist.lastUpdateTime ?: item.playlist.createdAt)?.toEpochSecond(ZoneOffset.UTC) ?: 0L
                    else -> 0L
                }
            }
        }.reversed(sortDescending)
    }

    val headerContent = @Composable {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp),
        ) {
            SortHeader(
                sortType = sortType,
                sortDescending = sortDescending,
                onSortTypeChange = onSortTypeChange,
                onSortDescendingChange = onSortDescendingChange,
                sortTypeText = { type ->
                    when (type) {
                        MixSortType.CREATE_DATE -> R.string.sort_by_create_date
                        MixSortType.NAME -> R.string.sort_by_name
                        MixSortType.LAST_UPDATED -> R.string.sort_by_last_updated
                    }
                },
            )
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { viewType = viewType.toggle() },
                modifier = Modifier.padding(horizontal = 6.dp),
            ) {
                Icon(
                    painter = painterResource(
                        when (viewType) {
                            LibraryViewType.LIST -> R.drawable.list
                            LibraryViewType.GRID -> R.drawable.grid_view
                        },
                    ),
                    contentDescription = null,
                )
            }
        }
    }

    val quickPlaylists = listOf(
        Triple(R.string.liked_songs, R.drawable.favorite, "auto_playlist/liked"),
        Triple(R.string.offline, R.drawable.offline, "auto_playlist/downloaded"),
        Triple(R.string.my_top, R.drawable.trending_up, "top_playlist/$topSize"),
        Triple(R.string.cached_playlist, R.drawable.cached, "cache_playlist/cached"),
    )

    Box(modifier = Modifier.fillMaxSize()) {
        when (viewType) {
            LibraryViewType.LIST -> {
                LazyColumn(
                    state = lazyListState,
                    contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
                ) {
                    item(key = "filter", contentType = CONTENT_TYPE_HEADER) {
                        filterContent()
                    }
                    item(key = "header", contentType = CONTENT_TYPE_HEADER) {
                        headerContent()
                    }
                    items(
                        items = quickPlaylists,
                        key = { "quick_${it.third}" },
                        contentType = { CONTENT_TYPE_PLAYLIST },
                    ) { (titleRes, iconRes, route) ->
                        ListItem(
                            title = stringResource(titleRes),
                            thumbnailContent = {
                                Icon(
                                    painter = painterResource(iconRes),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(ListThumbnailSize)
                                        .clip(RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { navController.navigate(route) },
                        )
                    }
                    items(
                        items = allItems,
                        key = { "${it::class.simpleName}_${it.id}" },
                        contentType = { item ->
                            when (item) {
                                is Artist -> CONTENT_TYPE_ARTIST
                                is Album -> CONTENT_TYPE_ALBUM
                                else -> CONTENT_TYPE_PLAYLIST
                            }
                        },
                    ) { item ->
                        when (item) {
                            is Artist -> LibraryArtistListItem(
                                navController = navController,
                                menuState = menuState,
                                coroutineScope = coroutineScope,
                                artist = item,
                                modifier = Modifier.animateItem(),
                            )
                            is Album -> LibraryAlbumListItem(
                                navController = navController,
                                menuState = menuState,
                                album = item,
                                isActive = item.id == mediaMetadata?.album?.id,
                                isPlaying = isPlaying,
                                modifier = Modifier.animateItem(),
                            )
                            is Playlist -> LibraryPlaylistListItem(
                                navController = navController,
                                menuState = menuState,
                                coroutineScope = coroutineScope,
                                playlist = item,
                                modifier = Modifier.animateItem(),
                            )
                            else -> Unit
                        }
                    }
                }
            }

            LibraryViewType.GRID -> {
                val cellSize = if (gridItemSize == GridItemSize.BIG) {
                    GridThumbnailHeight
                } else {
                    SmallGridThumbnailHeight
                }
                LazyVerticalGrid(
                    state = lazyGridState,
                    columns = GridCells.Adaptive(minSize = cellSize + 24.dp),
                    contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
                ) {
                    item(
                        key = "filter",
                        span = { GridItemSpan(maxLineSpan) },
                        contentType = CONTENT_TYPE_HEADER,
                    ) {
                        filterContent()
                    }
                    item(
                        key = "header",
                        span = { GridItemSpan(maxLineSpan) },
                        contentType = CONTENT_TYPE_HEADER,
                    ) {
                        headerContent()
                    }
                    items(
                        items = quickPlaylists,
                        key = { "quick_${it.third}" },
                        span = { GridItemSpan(maxLineSpan) },
                        contentType = { CONTENT_TYPE_PLAYLIST },
                    ) { (titleRes, iconRes, route) ->
                        ListItem(
                            title = stringResource(titleRes),
                            thumbnailContent = {
                                Icon(
                                    painter = painterResource(iconRes),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(ListThumbnailSize)
                                        .padding(10.dp),
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { navController.navigate(route) },
                        )
                    }
                    items(
                        items = allItems,
                        key = { "${it::class.simpleName}_${it.id}" },
                        contentType = { item ->
                            when (item) {
                                is Artist -> CONTENT_TYPE_ARTIST
                                is Album -> CONTENT_TYPE_ALBUM
                                else -> CONTENT_TYPE_PLAYLIST
                            }
                        },
                    ) { item ->
                        when (item) {
                            is Artist -> LibraryArtistGridItem(
                                navController = navController,
                                menuState = menuState,
                                coroutineScope = coroutineScope,
                                artist = item,
                                modifier = Modifier.animateItem(),
                            )
                            is Album -> LibraryAlbumGridItem(
                                navController = navController,
                                menuState = menuState,
                                coroutineScope = coroutineScope,
                                album = item,
                                isActive = item.id == mediaMetadata?.album?.id,
                                isPlaying = isPlaying,
                                modifier = Modifier.animateItem(),
                            )
                            is Playlist -> LibraryPlaylistGridItem(
                                navController = navController,
                                menuState = menuState,
                                coroutineScope = coroutineScope,
                                playlist = item,
                                context = context,
                                modifier = Modifier.animateItem(),
                            )
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}
