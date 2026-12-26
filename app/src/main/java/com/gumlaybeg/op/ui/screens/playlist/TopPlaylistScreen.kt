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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.gumlaybeg.op.LocalPlayerAwareWindowInsets
import com.gumlaybeg.op.LocalPlayerConnection
import com.gumlaybeg.op.R
import com.gumlaybeg.op.constants.MyTopFilter
import com.gumlaybeg.op.db.entities.Song
import com.gumlaybeg.op.extensions.toMediaItem
import com.gumlaybeg.op.extensions.togglePlayPause
import com.gumlaybeg.op.playback.queues.ListQueue
import com.gumlaybeg.op.ui.component.ChipsRow
import com.gumlaybeg.op.ui.component.EmptyPlaceholder
import com.gumlaybeg.op.ui.component.HideOnScrollFAB
import com.gumlaybeg.op.ui.component.LocalMenuState
import com.gumlaybeg.op.ui.component.SongListItem
import com.gumlaybeg.op.ui.menu.SelectionSongMenu
import com.gumlaybeg.op.ui.menu.SongMenu
import com.gumlaybeg.op.ui.utils.ItemWrapper
import com.gumlaybeg.op.ui.utils.backToMain
import com.gumlaybeg.op.utils.makeTimeString
import com.gumlaybeg.op.viewmodels.TopPlaylistViewModel

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun TopPlaylistScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: TopPlaylistViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val topSongs by viewModel.topSongs.collectAsState()
    val topPeriod by viewModel.topPeriod.collectAsState()
    val title = "${stringResource(R.string.my_top)} ${viewModel.top}"

    val wrappedSongs = remember(topSongs) {
        mutableStateListOf<ItemWrapper<Song>>().apply {
            addAll(topSongs.map { ItemWrapper(it) })
        }
    }
    var selection by remember { mutableStateOf(false) }

    if (selection) {
        BackHandler { selection = false }
    }

    val lazyListState = rememberLazyListState()
    val totalDuration = remember(topSongs) {
        topSongs.sumOf { it.song.duration.coerceAtLeast(0) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = lazyListState,
            contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "top_header") {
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
                            Icon(
                                painter = painterResource(R.drawable.trending_up),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = listOfNotNull(
                                        pluralStringResource(R.plurals.n_song, topSongs.size, topSongs.size),
                                        if (totalDuration > 0) makeTimeString(totalDuration * 1000L) else null,
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Button(
                                enabled = topSongs.isNotEmpty(),
                                onClick = {
                                    playerConnection.playQueue(
                                        ListQueue(
                                            title = title,
                                            items = topSongs.map { it.toMediaItem() },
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
                                enabled = topSongs.isNotEmpty(),
                                onClick = {
                                    playerConnection.playQueue(
                                        ListQueue(
                                            title = title,
                                            items = topSongs.shuffled().map { it.toMediaItem() },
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

            item(key = "period_chips") {
                ChipsRow(
                    chips = listOf(
                        MyTopFilter.ALL_TIME to stringResource(R.string.all_time),
                        MyTopFilter.YEAR to stringResource(R.string.past_year),
                        MyTopFilter.MONTH to stringResource(R.string.past_month),
                        MyTopFilter.WEEK to stringResource(R.string.past_week),
                        MyTopFilter.DAY to stringResource(R.string.past_24_hours),
                    ),
                    currentValue = topPeriod,
                    onValueUpdate = { viewModel.topPeriod.value = it },
                )
            }

            if (wrappedSongs.isEmpty()) {
                item(key = "empty") {
                    EmptyPlaceholder(
                        icon = R.drawable.trending_up,
                        text = stringResource(R.string.playlist_is_empty),
                    )
                }
            } else {
                itemsIndexed(
                    items = wrappedSongs,
                    key = { _, wrapper -> wrapper.item.id },
                ) { index, songWrapper ->
                    val isActive = songWrapper.item.id == mediaMetadata?.id
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .combinedClickable(
                                onClick = {
                                    if (selection) {
                                        songWrapper.isSelected = !songWrapper.isSelected
                                    } else if (isActive) {
                                        playerConnection.togglePlayPause()
                                    } else {
                                        playerConnection.playQueue(
                                            ListQueue(
                                                title = title,
                                                items = topSongs.map { it.toMediaItem() },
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
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(36.dp),
                        )

                        SongListItem(
                            song = songWrapper.item,
                            isActive = isActive,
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
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        HideOnScrollFAB(
            visible = topSongs.isNotEmpty() && !selection,
            lazyListState = lazyListState,
            icon = R.drawable.shuffle,
            onClick = {
                playerConnection.playQueue(
                    ListQueue(
                        title = title,
                        items = topSongs.shuffled().map { it.toMediaItem() },
                    ),
                )
            },
        )

        TopAppBar(
            title = {
                if (selection) {
                    Text("${wrappedSongs.count { it.isSelected }}")
                } else if (scrollBehavior.state.overlappedFraction > 0.5f) {
                    Text(title)
                }
            },
            navigationIcon = {
                com.gumlaybeg.op.ui.component.IconButton(
                    onClick = {
                        if (selection) selection = false else navController.navigateUp()
                    },
                    onLongClick = {
                        if (!selection) navController.backToMain()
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
                }
            },
            scrollBehavior = scrollBehavior,
        )
    }
}
