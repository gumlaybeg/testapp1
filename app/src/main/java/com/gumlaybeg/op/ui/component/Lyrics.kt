package com.gumlaybeg.op.ui.component

import android.annotation.SuppressLint
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gumlaybeg.op.LocalPlayerConnection
import com.gumlaybeg.op.R
import com.gumlaybeg.op.constants.LyricsClickKey
import com.gumlaybeg.op.constants.LyricsTextPositionKey
import com.gumlaybeg.op.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import com.gumlaybeg.op.lyrics.LyricsEntry
import com.gumlaybeg.op.lyrics.LyricsEntry.Companion.HEAD_LYRICS_ENTRY
import com.gumlaybeg.op.lyrics.LyricsUtils.findCurrentLineIndex
import com.gumlaybeg.op.lyrics.LyricsUtils.parseLyrics
import com.gumlaybeg.op.ui.menu.LyricsMenu
import com.gumlaybeg.op.ui.screens.settings.LyricsPosition
import com.gumlaybeg.op.ui.utils.fadingEdge
import com.gumlaybeg.op.utils.rememberEnumPreference
import com.gumlaybeg.op.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

const val ANIMATE_SCROLL_DURATION = 300L

@SuppressLint("UnusedBoxWithConstraintsScope")
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Lyrics(
    sliderPositionProvider: () -> Long?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = LocalMenuState.current
    val coroutineScope = rememberCoroutineScope()

    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val lyricsEntity by playerConnection.currentLyrics.collectAsState(initial = null)
    val lyrics = remember(lyricsEntity) { lyricsEntity?.lyrics?.trim() }

    val lyricsTextPosition by rememberEnumPreference(LyricsTextPositionKey, LyricsPosition.CENTER)
    val changeLyrics by rememberPreference(LyricsClickKey, true)

    val isSynced = remember(lyrics) {
        !lyrics.isNullOrEmpty() && lyrics.startsWith("[")
    }

    val lines = remember(lyrics, isSynced) {
        if (lyrics.isNullOrEmpty() || lyrics == LYRICS_NOT_FOUND) {
            emptyList()
        } else if (isSynced) {
            listOf(HEAD_LYRICS_ENTRY) + parseLyrics(lyrics)
        } else {
            lyrics.lines().mapIndexed { index, s -> LyricsEntry(index * 100L, s) }
        }
    }

    var currentLineIndex by remember { mutableIntStateOf(-1) }
    var deferredCurrentLineIndex by rememberSaveable { mutableIntStateOf(0) }
    var lastPreviewTime by rememberSaveable { mutableLongStateOf(0L) }

    var isSelecting by remember { mutableStateOf(false) }
    val selectedLines = remember { mutableStateListOf<Int>() }
    var showShareDialog by remember { mutableStateOf(false) }

    LaunchedEffect(lyrics) {
        if (lyrics.isNullOrEmpty() || !isSynced) {
            currentLineIndex = -1
            return@LaunchedEffect
        }
        while (isActive) {
            delay(50)
            val sliderPosition = sliderPositionProvider()
            val pos = sliderPosition ?: playerConnection.player.currentPosition
            currentLineIndex = findCurrentLineIndex(lines, pos)
        }
    }

    LaunchedEffect(isSelecting, lines) {
        if (!isSelecting) {
            selectedLines.clear()
        }
    }

    val lazyListState = rememberLazyListState()

    LaunchedEffect(currentLineIndex, lastPreviewTime) {
        if (isSynced && currentLineIndex >= 0 && System.currentTimeMillis() - lastPreviewTime > 4000L) {
            deferredCurrentLineIndex = currentLineIndex
            if (currentLineIndex < lines.size) {
                coroutineScope.launch {
                    lazyListState.animateScrollToItem(currentLineIndex)
                }
            }
        }
    }

    if (showShareDialog && mediaMetadata != null) {
        val textToShare = if (selectedLines.isNotEmpty()) {
            selectedLines.sorted().mapNotNull { lines.getOrNull(it)?.text }.joinToString("\n")
        } else {
            lines.joinToString("\n") { it.text }.trim()
        }
        ShareLyricsDialog(
            lyricsText = textToShare,
            mediaMetadata = mediaMetadata!!,
            onDismiss = {
                showShareDialog = false
                isSelecting = false
            },
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        when {
            lyrics == null -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.lyrics_not_found),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    FilledTonalIconButton(
                        onClick = {
                            mediaMetadata?.let { meta ->
                                menuState.show {
                                    LyricsMenu(
                                        lyricsProvider = { lyricsEntity },
                                        mediaMetadataProvider = { meta },
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            }
                        },
                    ) {
                        Icon(painterResource(R.drawable.more_horiz), contentDescription = null)
                    }
                }
            }
            lyrics == LYRICS_NOT_FOUND || lines.isEmpty() -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.lyrics_not_found),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    FilledTonalIconButton(
                        onClick = {
                            mediaMetadata?.let { meta ->
                                menuState.show {
                                    LyricsMenu(
                                        lyricsProvider = { lyricsEntity },
                                        mediaMetadataProvider = { meta },
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            }
                        },
                    ) {
                        Icon(painterResource(R.drawable.more_horiz), contentDescription = null)
                    }
                }
            }
            !isSynced -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 32.dp),
                    horizontalAlignment = when (lyricsTextPosition) {
                        LyricsPosition.LEFT -> Alignment.Start
                        LyricsPosition.CENTER -> Alignment.CenterHorizontally
                        LyricsPosition.RIGHT -> Alignment.End
                    },
                ) {
                    Text(
                        text = lyrics,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        textAlign = when (lyricsTextPosition) {
                            LyricsPosition.LEFT -> TextAlign.Left
                            LyricsPosition.CENTER -> TextAlign.Center
                            LyricsPosition.RIGHT -> TextAlign.Right
                        },
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            else -> {
                LazyColumn(
                    state = lazyListState,
                    contentPadding = PaddingValues(vertical = 96.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .fadingEdge(vertical = 48.dp),
                ) {
                    itemsIndexed(items = lines) { index, item ->
                        if (item.text.isEmpty() && index == 0) return@itemsIndexed

                        val isCurrent = index == currentLineIndex
                        val isLineSelected = index in selectedLines
                        val alpha by animateFloatAsState(
                            targetValue = when {
                                isLineSelected -> 1f
                                isCurrent -> 1f
                                else -> 0.45f
                            },
                            label = "lyricAlpha",
                        )
                        val bgColor by animateColorAsState(
                            targetValue = if (isLineSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                Color.Transparent
                            },
                            label = "lyricBg",
                        )

                        Text(
                            text = item.text,
                            fontSize = if (isCurrent) 24.sp else 20.sp,
                            lineHeight = if (isCurrent) 32.sp else 28.sp,
                            fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            textAlign = when (lyricsTextPosition) {
                                LyricsPosition.LEFT -> TextAlign.Left
                                LyricsPosition.CENTER -> TextAlign.Center
                                LyricsPosition.RIGHT -> TextAlign.Right
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(bgColor)
                                .combinedClickable(
                                    onClick = {
                                        if (isSelecting) {
                                            if (isLineSelected) {
                                                selectedLines.remove(index)
                                                if (selectedLines.isEmpty()) isSelecting = false
                                            } else {
                                                selectedLines.add(index)
                                            }
                                        } else if (changeLyrics) {
                                            playerConnection.seekTo(item.time)
                                            lastPreviewTime = System.currentTimeMillis()
                                        }
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        isSelecting = true
                                        if (index !in selectedLines) {
                                            selectedLines.add(index)
                                        }
                                    },
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .alpha(alpha),
                        )
                    }
                }
            }
        }

        // Bottom expressive toolbar for lyrics actions
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
        ) {
            HorizontalFloatingToolbar(
                expanded = true,
                colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
            ) {
                if (isSelecting) {
                    IconButton(onClick = { isSelecting = false }) {
                        Icon(painterResource(R.drawable.close), contentDescription = null)
                    }
                    IconButton(onClick = { showShareDialog = true }) {
                        Icon(painterResource(R.drawable.share), contentDescription = null)
                    }
                } else {
                    if (!lyrics.isNullOrEmpty() && lyrics != LYRICS_NOT_FOUND) {
                        IconButton(onClick = { showShareDialog = true }) {
                            Icon(painterResource(R.drawable.share), contentDescription = null)
                        }
                    }
                    IconButton(
                        onClick = {
                            mediaMetadata?.let { meta ->
                                menuState.show {
                                    LyricsMenu(
                                        lyricsProvider = { lyricsEntity },
                                        mediaMetadataProvider = { meta },
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            }
                        },
                    ) {
                        Icon(painterResource(R.drawable.more_horiz), contentDescription = null)
                    }
                }
            }
        }
    }
}
