package com.gumlaybeg.op.ui.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.BitmapDrawable
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Player.REPEAT_MODE_ALL
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.navigation.NavController
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.gumlaybeg.op.LocalPlayerConnection
import com.gumlaybeg.op.R
import com.gumlaybeg.op.constants.DarkModeKey
import com.gumlaybeg.op.constants.DefaultSmallButtonsShape
import com.gumlaybeg.op.constants.PlayerBackgroundStyle
import com.gumlaybeg.op.constants.PlayerBackgroundStyleKey
import com.gumlaybeg.op.constants.PlayerButtonsStyle
import com.gumlaybeg.op.constants.PlayerButtonsStyleKey
import com.gumlaybeg.op.constants.PlayerHorizontalPadding
import com.gumlaybeg.op.constants.PlayerTextAlignmentKey
import com.gumlaybeg.op.constants.PureBlackKey
import com.gumlaybeg.op.constants.RotateBackgroundKey
import com.gumlaybeg.op.constants.ShowLyricsKey
import com.gumlaybeg.op.constants.SliderStyle
import com.gumlaybeg.op.constants.SliderStyleKey
import com.gumlaybeg.op.constants.SmallButtonsShapeKey
import com.gumlaybeg.op.extensions.togglePlayPause
import com.gumlaybeg.op.extensions.toggleRepeatMode
import com.gumlaybeg.op.ui.component.BottomSheet
import com.gumlaybeg.op.ui.component.BottomSheetState
import com.gumlaybeg.op.ui.component.DefaultDialog
import com.gumlaybeg.op.ui.component.Lyrics
import com.gumlaybeg.op.ui.component.PlayerSliderTrack
import com.gumlaybeg.op.ui.component.rememberBottomSheetState
import com.gumlaybeg.op.ui.menu.PlayerMenu
import com.gumlaybeg.op.ui.screens.settings.DarkMode
import com.gumlaybeg.op.ui.screens.settings.PlayerTextAlignment
import com.gumlaybeg.op.ui.theme.extractGradientColors
import com.gumlaybeg.op.utils.getSmallButtonShape
import com.gumlaybeg.op.utils.makeTimeString
import com.gumlaybeg.op.utils.rememberEnumPreference
import com.gumlaybeg.op.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import me.saket.squiggles.SquigglySlider

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun BottomSheetPlayer(
    state: BottomSheetState,
    navController: NavController,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val playbackState by playerConnection.playbackState.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val currentFormat by playerConnection.currentFormat.collectAsState(initial = null)
    val queueTitle by playerConnection.queueTitle.collectAsState()
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()

    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
    val isSystemDark = isSystemInDarkTheme()
    val useDarkTheme = remember(darkTheme, isSystemDark) {
        if (darkTheme == DarkMode.AUTO) isSystemDark else darkTheme == DarkMode.ON
    }

    val playerBackground by rememberEnumPreference(
        PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.DEFAULT,
    )
    val playerButtonsStyle by rememberEnumPreference(
        PlayerButtonsStyleKey,
        defaultValue = PlayerButtonsStyle.DEFAULT,
    )
    val sliderStyle by rememberEnumPreference(
        SliderStyleKey,
        defaultValue = SliderStyle.DEFAULT,
    )
    val playerTextAlignment by rememberEnumPreference(
        PlayerTextAlignmentKey,
        defaultValue = PlayerTextAlignment.CENTER,
    )
    var showLyrics by rememberPreference(ShowLyricsKey, defaultValue = false)
    val smallButtonsShapeName by rememberPreference(
        SmallButtonsShapeKey,
        defaultValue = DefaultSmallButtonsShape,
    )
    val rotateBackground by rememberPreference(RotateBackgroundKey, defaultValue = false)

    val smallButtonShape = remember(smallButtonsShapeName) {
        getSmallButtonShape(smallButtonsShapeName)
    }.toShape()

    var position by remember { mutableLongStateOf(playerConnection.player.currentPosition) }
    var duration by remember { mutableLongStateOf(playerConnection.player.duration) }
    var sliderPosition by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(playbackState, isPlaying) {
        while (isActive) {
            position = playerConnection.player.currentPosition
            duration = playerConnection.player.duration
            delay(150L)
        }
    }

    val sleepTimer = playerConnection.service.sleepTimer
    val sleepTimerEnabled = remember(
        sleepTimer.triggerTime,
        sleepTimer.pauseWhenSongEnd,
    ) {
        sleepTimer.isActive
    }

    var showPlayerMenu by rememberSaveable { mutableStateOf(false) }
    var showSleepTimerDialog by rememberSaveable { mutableStateOf(false) }
    var showDetailsDialog by rememberSaveable { mutableStateOf(false) }
    var showFullscreenLyrics by rememberSaveable { mutableStateOf(false) }

    val defaultSurfaceColor = if (useDarkTheme && pureBlack) {
        Color.Black
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    var gradientColors by remember {
        mutableStateOf(listOf(defaultSurfaceColor, defaultSurfaceColor))
    }

    LaunchedEffect(mediaMetadata?.thumbnailUrl, playerBackground, useDarkTheme) {
        if (playerBackground == PlayerBackgroundStyle.GRADIENT) {
            val url = mediaMetadata?.thumbnailUrl
            if (url != null) {
                val colors = withContext(Dispatchers.IO) {
                    runCatching {
                        val loader = ImageLoader(context)
                        val request = ImageRequest.Builder(context)
                            .data(url)
                            .allowHardware(false)
                            .build()
                        val result = loader.execute(request) as? SuccessResult
                        val bitmap = (result?.drawable as? BitmapDrawable)?.bitmap
                        bitmap?.extractGradientColors(darkTheme = true)
                    }.getOrNull()
                }
                if (!colors.isNullOrEmpty()) {
                    gradientColors = colors
                }
            }
        }
    }

    val onBackgroundColor = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.onSurface
        PlayerBackgroundStyle.GRADIENT, PlayerBackgroundStyle.BLUR -> Color.White
    }

    val backgroundAccentColor = when (playerButtonsStyle) {
        PlayerButtonsStyle.DEFAULT -> if (playerBackground == PlayerBackgroundStyle.DEFAULT) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.White
        }
        PlayerButtonsStyle.SECONDARY -> MaterialTheme.colorScheme.secondary
    }

    val playButtonContainerColor by animateColorAsState(
        targetValue = if (isPlaying) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.primary
        },
        label = "playButtonContainer",
    )
    val playButtonContentColor by animateColorAsState(
        targetValue = if (isPlaying) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onPrimary
        },
        label = "playButtonContent",
    )
    val playButtonCorner by animateDpAsState(
        targetValue = if (isPlaying) 24.dp else 36.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "playButtonCorner",
    )

    val queueSheetState = rememberBottomSheetState(
        dismissedBound = 0.dp,
        expandedBound = state.expandedBound,
        collapsedBound = 0.dp,
    )

    val rotationTransition = rememberInfiniteTransition(label = "bgRotation")
    val bgRotationAngle by rotationTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bgRotationAngle",
    )

    if (showSleepTimerDialog) {
        SleepTimerDialog(onDismiss = { showSleepTimerDialog = false })
    }

    if (showPlayerMenu) {
        PlayerMenu(
            mediaMetadata = mediaMetadata,
            navController = navController,
            playerBottomSheetState = state,
            isQueueTrigger = false,
            onShowDetailsDialog = { showDetailsDialog = true },
            onDismiss = { showPlayerMenu = false },
        )
    }

    if (showDetailsDialog && mediaMetadata != null) {
        val currentMeta = mediaMetadata!!
        DefaultDialog(
            onDismiss = { showDetailsDialog = false },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.info),
                    contentDescription = null,
                )
            },
            title = {
                Text(stringResource(R.string.details))
            },
            buttons = {
                TextButton(onClick = { showDetailsDialog = false }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                DetailRow(
                    label = currentMeta.title,
                    value = currentMeta.artists.joinToString { it.name },
                    onCopy = {
                        copyText(context, "https://music.youtube.com/watch?v=${currentMeta.id}")
                    },
                )
                HorizontalDivider()
                currentFormat?.let { fmt ->
                    DetailRow(label = stringResource(R.string.mime_type), value = fmt.mimeType)
                    DetailRow(label = "Codecs", value = fmt.codecs)
                    DetailRow(label = "itag", value = fmt.itag.toString())
                    DetailRow(label = stringResource(R.string.bitrate), value = "${fmt.bitrate / 1000} kbps")
                    fmt.sampleRate?.let { sr ->
                        DetailRow(label = stringResource(R.string.sample_rate), value = "$sr Hz")
                    }
                    fmt.loudnessDb?.let { db ->
                        DetailRow(label = stringResource(R.string.loudness), value = "$db dB")
                    }
                }
            }
        }
    }

    if (showFullscreenLyrics) {
        val lyricsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFullscreenLyrics = false },
            sheetState = lyricsSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .padding(bottom = 16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    AsyncImage(
                        model = mediaMetadata?.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mediaMetadata?.title.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = mediaMetadata?.artists?.joinToString { it.name }.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { playerConnection.player.togglePlayPause() },
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isPlaying) R.drawable.pause else R.drawable.play,
                            ),
                            contentDescription = null,
                        )
                    }
                    IconButton(onClick = { showFullscreenLyrics = false }) {
                        Icon(
                            painter = painterResource(R.drawable.fullscreen_exit),
                            contentDescription = null,
                        )
                    }
                }
                HorizontalDivider()
                Box(modifier = Modifier.weight(1f)) {
                    Lyrics(
                        sliderPositionProvider = { sliderPosition ?: position },
                    )
                }
            }
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    BottomSheet(
        state = state,
        modifier = modifier,
        background = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(defaultSurfaceColor),
            ) {
                when (playerBackground) {
                    PlayerBackgroundStyle.DEFAULT -> Unit
                    PlayerBackgroundStyle.GRADIENT -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = gradientColors + listOf(Color.Black.copy(alpha = 0.85f)),
                                    ),
                                ),
                        )
                    }
                    PlayerBackgroundStyle.BLUR -> {
                        AsyncImage(
                            model = mediaMetadata?.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (rotateBackground) {
                                        Modifier.graphicsLayer {
                                            rotationZ = bgRotationAngle
                                            scaleX = 1.5f
                                            scaleY = 1.5f
                                        }
                                    } else {
                                        Modifier
                                    },
                                )
                                .blur(72.dp),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.52f)),
                        )
                    }
                }
            }
        },
        onDismiss = {
            playerConnection.player.stop()
            playerConnection.player.clearMediaItems()
        },
        collapsedContent = {
            MiniPlayer(
                position = position,
                duration = duration,
            )
        },
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal)),
        ) {
            val controlsContent: @Composable () -> Unit = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Song Title + Artists + Like button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayerHorizontalPadding),
                    ) {
                        Column(
                            horizontalAlignment = if (playerTextAlignment == PlayerTextAlignment.CENTER) {
                                Alignment.CenterHorizontally
                            } else {
                                Alignment.Start
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = if (playerTextAlignment == PlayerTextAlignment.CENTER) {
                                    Arrangement.Center
                                } else {
                                    Arrangement.Start
                                },
                            ) {
                                if (mediaMetadata?.explicit == true) {
                                    Icon(
                                        painter = painterResource(R.drawable.explicit),
                                        contentDescription = null,
                                        tint = onBackgroundColor.copy(alpha = 0.8f),
                                        modifier = Modifier
                                            .size(18.dp)
                                            .padding(end = 4.dp),
                                    )
                                }
                                AnimatedContent(
                                    targetState = mediaMetadata?.title.orEmpty(),
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "playerTitle",
                                ) { titleText ->
                                    Text(
                                        text = titleText,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = onBackgroundColor,
                                        textAlign = if (playerTextAlignment == PlayerTextAlignment.CENTER) {
                                            TextAlign.Center
                                        } else {
                                            TextAlign.Start
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.basicMarquee(),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            val artists = mediaMetadata?.artists.orEmpty()
                            Row(
                                horizontalArrangement = if (playerTextAlignment == PlayerTextAlignment.CENTER) {
                                    Arrangement.Center
                                } else {
                                    Arrangement.Start
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .basicMarquee(),
                            ) {
                                artists.forEachIndexed { index, artist ->
                                    Text(
                                        text = artist.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = onBackgroundColor.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        modifier = Modifier.clickable(enabled = artist.id != null) {
                                            artist.id?.let { id ->
                                                navController.navigate("artist/$id")
                                                state.collapseSoft()
                                            }
                                        },
                                    )
                                    if (index < artists.lastIndex) {
                                        Text(
                                            text = ", ",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = onBackgroundColor.copy(alpha = 0.78f),
                                        )
                                    }
                                }
                            }
                        }

                        if (playerTextAlignment == PlayerTextAlignment.SIDED) {
                            Spacer(modifier = Modifier.width(8.dp))
                            val isLiked = currentSong?.song?.liked == true
                            FilledTonalIconButton(
                                onClick = { playerConnection.toggleLike() },
                                shape = smallButtonShape,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = onBackgroundColor.copy(alpha = 0.12f),
                                    contentColor = if (isLiked) MaterialTheme.colorScheme.error else onBackgroundColor,
                                ),
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (isLiked) R.drawable.favorite else R.drawable.favorite_border,
                                    ),
                                    contentDescription = null,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Seekbar
                    val safeDuration = duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
                    val currentSliderValue = (sliderPosition ?: position).coerceIn(0L, safeDuration.coerceAtLeast(1L)).toFloat()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayerHorizontalPadding),
                    ) {
                        when (sliderStyle) {
                            SliderStyle.DEFAULT -> {
                                Slider(
                                    value = currentSliderValue,
                                    valueRange = 0f..(if (safeDuration > 0L) safeDuration.toFloat() else 1f),
                                    onValueChange = { sliderPosition = it.toLong() },
                                    onValueChangeFinished = {
                                        sliderPosition?.let {
                                            playerConnection.seekTo(it)
                                            position = it
                                        }
                                        sliderPosition = null
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = backgroundAccentColor,
                                        activeTrackColor = backgroundAccentColor,
                                        inactiveTrackColor = onBackgroundColor.copy(alpha = 0.2f),
                                    ),
                                )
                            }
                            SliderStyle.SQUIGGLY -> {
                                SquigglySlider(
                                    value = currentSliderValue,
                                    valueRange = 0f..(if (safeDuration > 0L) safeDuration.toFloat() else 1f),
                                    onValueChange = { sliderPosition = it.toLong() },
                                    onValueChangeFinished = {
                                        sliderPosition?.let {
                                            playerConnection.seekTo(it)
                                            position = it
                                        }
                                        sliderPosition = null
                                    },
                                    squigglesSpec = SquigglySlider.SquigglesSpec(
                                        amplitude = if (isPlaying) 3.dp else 0.dp,
                                    ),
                                    colors = SliderDefaults.colors(
                                        thumbColor = backgroundAccentColor,
                                        activeTrackColor = backgroundAccentColor,
                                        inactiveTrackColor = onBackgroundColor.copy(alpha = 0.2f),
                                    ),
                                )
                            }
                            SliderStyle.SLIM -> {
                                val slimRangeEnd = if (safeDuration > 0L) safeDuration.toFloat() else 1f
                                val slimSliderState = remember(slimRangeEnd) {
                                    SliderState(
                                        value = currentSliderValue.coerceIn(0f, slimRangeEnd),
                                        trackRange = 0f..slimRangeEnd,
                                    )
                                }
                                LaunchedEffect(currentSliderValue, slimRangeEnd) {
                                    if (sliderPosition == null) {
                                        slimSliderState.value = currentSliderValue.coerceIn(0f, slimRangeEnd)
                                    }
                                }
                                Slider(
                                    state = slimSliderState,
                                    onValueChange = {
                                        slimSliderState.value = it
                                        sliderPosition = it.toLong()
                                    },
                                    onValueChangeFinished = {
                                        sliderPosition?.let {
                                            playerConnection.seekTo(it)
                                            position = it
                                        }
                                        sliderPosition = null
                                    },
                                    thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                                    track = { sliderState ->
                                        PlayerSliderTrack(
                                            sliderState = sliderState,
                                            colors = SliderDefaults.colors(
                                                activeTrackColor = backgroundAccentColor,
                                                inactiveTrackColor = onBackgroundColor.copy(alpha = 0.2f),
                                            ),
                                        )
                                    },
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                        ) {
                            Text(
                                text = makeTimeString(sliderPosition ?: position),
                                style = MaterialTheme.typography.labelMedium,
                                color = onBackgroundColor.copy(alpha = 0.75f),
                            )
                            Text(
                                text = if (safeDuration > 0L) makeTimeString(safeDuration) else "--:--",
                                style = MaterialTheme.typography.labelMedium,
                                color = onBackgroundColor.copy(alpha = 0.75f),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Expressive Playback Controls Row
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PlayerHorizontalPadding),
                    ) {
                        val isLiked = currentSong?.song?.liked == true

                        if (playerTextAlignment == PlayerTextAlignment.CENTER) {
                            FilledTonalIconButton(
                                onClick = { playerConnection.toggleLike() },
                                shape = smallButtonShape,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = onBackgroundColor.copy(alpha = 0.12f),
                                    contentColor = if (isLiked) MaterialTheme.colorScheme.error else onBackgroundColor,
                                ),
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (isLiked) R.drawable.favorite else R.drawable.favorite_border,
                                    ),
                                    contentDescription = null,
                                )
                            }
                        } else {
                            FilledIconToggleButton(
                                checked = shuffleModeEnabled,
                                onCheckedChange = { playerConnection.toggleShuffle() },
                                shape = smallButtonShape,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (shuffleModeEnabled) R.drawable.shuffle_on else R.drawable.shuffle,
                                    ),
                                    contentDescription = stringResource(R.string.shuffle),
                                )
                            }
                        }

                        FilledTonalIconButton(
                            enabled = canSkipPrevious,
                            onClick = { playerConnection.player.seekToPreviousMediaItem() },
                            shape = smallButtonShape,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = onBackgroundColor.copy(alpha = 0.14f),
                                contentColor = onBackgroundColor,
                            ),
                            modifier = Modifier.size(56.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.skip_previous),
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                            )
                        }

                        // Morphing MD3E Play/Pause button with expressive LoadingIndicator when buffering
                        Surface(
                            shape = RoundedCornerShape(playButtonCorner),
                            color = playButtonContainerColor,
                            contentColor = playButtonContentColor,
                            tonalElevation = 6.dp,
                            modifier = Modifier
                                .size(width = 84.dp, height = 72.dp)
                                .clip(RoundedCornerShape(playButtonCorner))
                                .clickable {
                                    if (playbackState == Player.STATE_ENDED) {
                                        playerConnection.player.seekTo(0, 0)
                                        playerConnection.player.playWhenReady = true
                                    } else {
                                        playerConnection.player.togglePlayPause()
                                    }
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (playbackState == Player.STATE_BUFFERING) {
                                    LoadingIndicator(
                                        color = playButtonContentColor,
                                        modifier = Modifier.size(36.dp),
                                    )
                                } else {
                                    Icon(
                                        painter = painterResource(
                                            when {
                                                playbackState == Player.STATE_ENDED -> R.drawable.replay
                                                isPlaying -> R.drawable.pause
                                                else -> R.drawable.play
                                            },
                                        ),
                                        contentDescription = null,
                                        modifier = Modifier.size(34.dp),
                                    )
                                }
                            }
                        }

                        FilledTonalIconButton(
                            enabled = canSkipNext,
                            onClick = { playerConnection.player.seekToNext() },
                            shape = smallButtonShape,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = onBackgroundColor.copy(alpha = 0.14f),
                                contentColor = onBackgroundColor,
                            ),
                            modifier = Modifier.size(56.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.skip_next),
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                            )
                        }

                        FilledTonalIconButton(
                            onClick = { playerConnection.player.toggleRepeatMode() },
                            shape = smallButtonShape,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = onBackgroundColor.copy(alpha = 0.12f),
                                contentColor = if (repeatMode != Player.REPEAT_MODE_OFF) {
                                    backgroundAccentColor
                                } else {
                                    onBackgroundColor
                                },
                            ),
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                painter = painterResource(
                                    when (repeatMode) {
                                        REPEAT_MODE_ONE -> R.drawable.repeat_one_on
                                        REPEAT_MODE_ALL -> R.drawable.repeat_on
                                        else -> R.drawable.repeat
                                    },
                                ),
                                contentDescription = null,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Bottom MD3E HorizontalFloatingToolbar
                    HorizontalFloatingToolbar(
                        expanded = true,
                        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
                    ) {
                        IconButton(
                            onClick = { playerConnection.toggleShuffle() },
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (shuffleModeEnabled) R.drawable.shuffle_on else R.drawable.shuffle,
                                ),
                                contentDescription = stringResource(R.string.shuffle),
                            )
                        }

                        IconButton(
                            onClick = { showLyrics = !showLyrics },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.lyrics),
                                contentDescription = null,
                                modifier = Modifier.alpha(if (showLyrics) 1f else 0.7f),
                            )
                        }

                        IconButton(
                            onClick = { showFullscreenLyrics = true },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.fullscreen),
                                contentDescription = null,
                            )
                        }

                        IconButton(
                            onClick = { showSleepTimerDialog = true },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.bedtime),
                                contentDescription = stringResource(R.string.sleep_timer),
                                modifier = Modifier.alpha(if (sleepTimerEnabled) 1f else 0.7f),
                            )
                        }

                        IconButton(
                            onClick = { queueSheetState.expandSoft() },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.queue_music),
                                contentDescription = stringResource(R.string.queue),
                            )
                        }

                        IconButton(
                            onClick = { showPlayerMenu = true },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.more_vert),
                                contentDescription = null,
                            )
                        }
                    }
                }
            }

            if (isLandscape) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        Thumbnail(
                            sliderPositionProvider = { sliderPosition ?: position },
                            onOpenFullscreenLyrics = { showFullscreenLyrics = true },
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1.1f),
                    ) {
                        controlsContent()
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 16.dp),
                ) {
                    // Top bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                    ) {
                        FilledTonalIconButton(
                            onClick = { state.collapseSoft() },
                            shape = smallButtonShape,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = onBackgroundColor.copy(alpha = 0.12f),
                                contentColor = onBackgroundColor,
                            ),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.expand_more),
                                contentDescription = null,
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp),
                        ) {
                            Text(
                                text = queueTitle?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.queue),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = onBackgroundColor.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        FilledTonalIconButton(
                            onClick = { showPlayerMenu = true },
                            shape = smallButtonShape,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = onBackgroundColor.copy(alpha = 0.12f),
                                contentColor = onBackgroundColor,
                            ),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.more_vert),
                                contentDescription = null,
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        Thumbnail(
                            sliderPositionProvider = { sliderPosition ?: position },
                            onOpenFullscreenLyrics = { showFullscreenLyrics = true },
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    controlsContent()
                }
            }
        }

        Queue(
            state = queueSheetState,
            playerBottomSheetState = state,
            navController = navController,
            backgroundColor = defaultSurfaceColor,
            onBackgroundColor = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    onCopy: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onCopy != null) Modifier.clickable(onClick = onCopy) else Modifier,
            )
            .padding(vertical = 2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun copyText(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("YinLe", text))
    Toast.makeText(context, R.string.link_copied, Toast.LENGTH_SHORT).show()
}
