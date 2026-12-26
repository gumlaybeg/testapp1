package com.gumlaybeg.op.ui.player

import android.annotation.SuppressLint
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.gumlaybeg.op.LocalPlayerConnection
import com.gumlaybeg.op.R
import com.gumlaybeg.op.constants.ListThumbnailSize
import com.gumlaybeg.op.constants.QueueEditLockKey
import com.gumlaybeg.op.constants.ThumbnailCornerRadius
import com.gumlaybeg.op.extensions.metadata
import com.gumlaybeg.op.extensions.toggleRepeatMode
import com.gumlaybeg.op.ui.component.BottomSheet
import com.gumlaybeg.op.ui.component.BottomSheetState
import com.gumlaybeg.op.ui.component.DefaultDialog
import com.gumlaybeg.op.ui.component.ListItem
import com.gumlaybeg.op.ui.component.PlayingIndicatorBox
import com.gumlaybeg.op.ui.menu.PlayerMenu
import com.gumlaybeg.op.utils.joinByBullet
import com.gumlaybeg.op.utils.makeTimeString
import com.gumlaybeg.op.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.math.roundToInt

@SuppressLint("UnrememberedMutableState")
@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun Queue(
    state: BottomSheetState,
    playerBottomSheetState: BottomSheetState,
    navController: NavController,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    onBackgroundColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val isPlaying by playerConnection.isPlaying.collectAsState()
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()
    val currentWindowIndex by playerConnection.currentWindowIndex.collectAsState()
    val queueWindows by playerConnection.queueWindows.collectAsState()
    val queueTitle by playerConnection.queueTitle.collectAsState()
    val currentMediaMetadata by playerConnection.mediaMetadata.collectAsState()

    var locked by rememberPreference(QueueEditLockKey, defaultValue = false)
    var showSleepTimerDialog by rememberSaveable { mutableStateOf(false) }
    var showQueueMenu by rememberSaveable { mutableStateOf(false) }

    val sleepTimer = playerConnection.service.sleepTimer
    val sleepTimerEnabled = remember(
        sleepTimer.triggerTime,
        sleepTimer.pauseWhenSongEnd,
    ) {
        sleepTimer.isActive
    }

    var sleepTimerTimeLeft by remember { mutableLongStateOf(0L) }
    LaunchedEffect(sleepTimerEnabled, sleepTimer.triggerTime) {
        while (isActive && sleepTimer.triggerTime > 0L) {
            sleepTimerTimeLeft = (sleepTimer.triggerTime - System.currentTimeMillis()).coerceAtLeast(0L)
            delay(1000L)
        }
        sleepTimerTimeLeft = 0L
    }

    if (showSleepTimerDialog) {
        SleepTimerDialog(
            onDismiss = { showSleepTimerDialog = false },
        )
    }

    if (showQueueMenu) {
        PlayerMenu(
            mediaMetadata = currentMediaMetadata,
            navController = navController,
            playerBottomSheetState = playerBottomSheetState,
            isQueueTrigger = false,
            onShowDetailsDialog = {},
            onDismiss = { showQueueMenu = false },
        )
    }

    val mutableQueueWindows = remember { mutableStateOf(queueWindows) }
    LaunchedEffect(queueWindows) {
        mutableQueueWindows.value = queueWindows
    }

    val queueDurationSeconds = remember(mutableQueueWindows.value) {
        mutableQueueWindows.value.sumOf { window ->
            (window.mediaItem.metadata?.duration ?: 0).coerceAtLeast(0)
        }
    }

    val lazyListState = rememberLazyListState()
    var dragFromIndex by remember { mutableStateOf<Int?>(null) }
    var dragToIndex by remember { mutableStateOf<Int?>(null) }

    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        if (locked) return@rememberReorderableLazyListState
        val list = mutableQueueWindows.value.toMutableList()
        if (from.index in list.indices && to.index in list.indices) {
            if (dragFromIndex == null) {
                dragFromIndex = from.index
            }
            dragToIndex = to.index
            list.add(to.index, list.removeAt(from.index))
            mutableQueueWindows.value = list
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    LaunchedEffect(state.isExpanded, currentWindowIndex) {
        if (state.isExpanded && currentWindowIndex in mutableQueueWindows.value.indices) {
            lazyListState.scrollToItem(currentWindowIndex)
        }
    }

    BottomSheet(
        state = state,
        modifier = modifier,
        background = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backgroundColor),
            )
        },
        collapsedContent = {},
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        ) {
            // Top expressive header card
            Surface(
                shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    // Drag pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 10.dp)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = queueTitle?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.queue),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = onBackgroundColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = joinByBullet(
                                    pluralStringResource(
                                        R.plurals.n_song,
                                        mutableQueueWindows.value.size,
                                        mutableQueueWindows.value.size,
                                    ),
                                    if (queueDurationSeconds > 0) {
                                        makeTimeString(queueDurationSeconds * 1000L)
                                    } else {
                                        null
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (sleepTimerEnabled) {
                            FilledTonalButton(
                                onClick = { showSleepTimerDialog = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.padding(end = 6.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.bedtime),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (sleepTimer.pauseWhenSongEnd) {
                                        stringResource(R.string.end_of_song)
                                    } else {
                                        makeTimeString(sleepTimerTimeLeft)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }

                        FilledTonalIconButton(
                            onClick = { state.collapseSoft() },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.expand_more),
                                contentDescription = null,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Expressive action toolbar row
                    HorizontalFloatingToolbar(
                        expanded = true,
                        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        FilledIconToggleButton(
                            checked = shuffleModeEnabled,
                            onCheckedChange = { playerConnection.toggleShuffle() },
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (shuffleModeEnabled) R.drawable.shuffle_on else R.drawable.shuffle,
                                ),
                                contentDescription = stringResource(R.string.shuffle),
                            )
                        }

                        IconButton(
                            onClick = { playerConnection.player.toggleRepeatMode() },
                        ) {
                            Icon(
                                painter = painterResource(
                                    when (repeatMode) {
                                        Player.REPEAT_MODE_ONE -> R.drawable.repeat_one_on
                                        Player.REPEAT_MODE_ALL -> R.drawable.repeat_on
                                        else -> R.drawable.repeat
                                    },
                                ),
                                contentDescription = null,
                            )
                        }

                        IconButton(
                            onClick = { showSleepTimerDialog = true },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.bedtime),
                                contentDescription = stringResource(R.string.sleep_timer),
                                tint = if (sleepTimerEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }

                        FilledIconToggleButton(
                            checked = locked,
                            onCheckedChange = { locked = it },
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (locked) R.drawable.lock else R.drawable.lock_open,
                                ),
                                contentDescription = null,
                            )
                        }

                        IconButton(
                            enabled = !locked && mutableQueueWindows.value.size > 1,
                            onClick = {
                                val currentIdx = playerConnection.player.currentMediaItemIndex
                                if (currentIdx > 0) {
                                    playerConnection.player.removeMediaItems(0, currentIdx)
                                }
                                val afterIdx = playerConnection.player.currentMediaItemIndex + 1
                                val total = playerConnection.player.mediaItemCount
                                if (afterIdx < total) {
                                    playerConnection.player.removeMediaItems(afterIdx, total)
                                }
                            },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.clear_all),
                                contentDescription = null,
                            )
                        }

                        IconButton(
                            onClick = { showQueueMenu = true },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.more_vert),
                                contentDescription = null,
                            )
                        }
                    }
                }
            }

            // Reorderable queue list
            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(
                    top = 8.dp,
                    bottom = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding() + 24.dp,
                    start = 8.dp,
                    end = 8.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .weight(1f)
                    .nestedScroll(state.preUpPostDownNestedScrollConnection),
            ) {
                itemsIndexed(
                    items = mutableQueueWindows.value,
                    key = { index, window -> "${window.firstPeriodIndex}_${window.mediaItem.mediaId}_$index" },
                ) { index, window ->
                    ReorderableItem(
                        state = reorderableState,
                        key = "${window.firstPeriodIndex}_${window.mediaItem.mediaId}_$index",
                    ) { isDragging ->
                        val isCurrentSong = index == currentWindowIndex
                        val metadata = window.mediaItem.metadata
                        val elevationBg by animateColorAsState(
                            targetValue = when {
                                isDragging -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                isCurrentSong -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                else -> Color.Transparent
                            },
                            label = "queueItemBg",
                        )

                        val rowContent: @Composable () -> Unit = {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = elevationBg,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                ListItem(
                                    title = metadata?.title
                                        ?: window.mediaItem.mediaMetadata.title?.toString().orEmpty(),
                                    subtitle = joinByBullet(
                                        metadata?.artists?.joinToString { it.name }
                                            ?: window.mediaItem.mediaMetadata.artist?.toString(),
                                        metadata?.duration?.takeIf { it > 0 }?.let { makeTimeString(it * 1000L) },
                                    ),
                                    isActive = isCurrentSong,
                                    thumbnailContent = {
                                        AsyncImage(
                                            model = metadata?.thumbnailUrl
                                                ?: window.mediaItem.mediaMetadata.artworkUri,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(ListThumbnailSize)
                                                .clip(RoundedCornerShape(ThumbnailCornerRadius)),
                                        )
                                        PlayingIndicatorBox(
                                            isActive = isCurrentSong,
                                            playWhenReady = isPlaying,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    color = Color.Black.copy(alpha = 0.45f),
                                                    shape = RoundedCornerShape(ThumbnailCornerRadius),
                                                ),
                                        )
                                    },
                                    trailingContent = {
                                        if (!locked) {
                                            if (!isCurrentSong) {
                                                IconButton(
                                                    onClick = {
                                                        playerConnection.player.removeMediaItem(window.firstPeriodIndex)
                                                    },
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.close),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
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
                                                        if (from != null && to != null && from != to &&
                                                            from in queueWindows.indices && to in queueWindows.indices
                                                        ) {
                                                            playerConnection.player.moveMediaItem(
                                                                queueWindows[from].firstPeriodIndex,
                                                                queueWindows[to].firstPeriodIndex,
                                                            )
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
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {
                                                if (isCurrentSong) {
                                                    playerConnection.togglePlayPause()
                                                } else {
                                                    playerConnection.player.seekToDefaultPosition(window.firstPeriodIndex)
                                                    playerConnection.player.playWhenReady = true
                                                }
                                            },
                                            onLongClick = {
                                                val songId = metadata?.id ?: window.mediaItem.mediaId
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(
                                                        Intent.EXTRA_TEXT,
                                                        "https://music.youtube.com/watch?v=$songId",
                                                    )
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, null))
                                            },
                                        ),
                                )
                            }
                        }

                        rowContent()
                    }
                }
            }
        }
    }
}

@Composable
fun SleepTimerDialog(
    onDismiss: () -> Unit,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val sleepTimer = playerConnection.service.sleepTimer
    val isActive = sleepTimer.isActive
    var sliderValue by remember { mutableFloatStateOf(30f) }

    var remainingMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isActive, sleepTimer.triggerTime) {
        while (isActive && sleepTimer.triggerTime > 0L) {
            remainingMs = (sleepTimer.triggerTime - System.currentTimeMillis()).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    DefaultDialog(
        onDismiss = onDismiss,
        icon = {
            Icon(
                painter = painterResource(R.drawable.bedtime),
                contentDescription = null,
            )
        },
        title = {
            Text(stringResource(R.string.sleep_timer))
        },
        buttons = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
            if (isActive) {
                Button(
                    onClick = {
                        sleepTimer.clear()
                        onDismiss()
                    },
                ) {
                    Text(stringResource(R.string.reset))
                }
            } else {
                Button(
                    onClick = {
                        sleepTimer.start(sliderValue.roundToInt())
                        onDismiss()
                    },
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        },
    ) {
        if (isActive) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (sleepTimer.pauseWhenSongEnd) {
                        stringResource(R.string.end_of_song)
                    } else {
                        makeTimeString(remainingMs)
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${sliderValue.roundToInt()} min",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )

                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it },
                    valueRange = 5f..120f,
                    steps = 22,
                    modifier = Modifier.fillMaxWidth(),
                )

                HorizontalDivider()

                FilledTonalButton(
                    onClick = {
                        sleepTimer.start(-1)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.music_note),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.end_of_song))
                }
            }
        }
    }
}
