package com.gumlaybeg.op.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.gumlaybeg.op.LocalPlayerAwareWindowInsets
import com.gumlaybeg.op.R
import com.gumlaybeg.op.constants.AudioNormalizationKey
import com.gumlaybeg.op.constants.AudioQuality
import com.gumlaybeg.op.constants.AudioQualityKey
import com.gumlaybeg.op.constants.AutoLoadMoreKey
import com.gumlaybeg.op.constants.AutoSkipNextOnErrorKey
import com.gumlaybeg.op.constants.PersistentQueueKey
import com.gumlaybeg.op.constants.SimilarContent
import com.gumlaybeg.op.constants.SkipSilenceKey
import com.gumlaybeg.op.constants.StopMusicOnTaskClearKey
import com.gumlaybeg.op.ui.component.EnumListPreference
import com.gumlaybeg.op.ui.component.IconButton
import com.gumlaybeg.op.ui.component.SettingsSection
import com.gumlaybeg.op.ui.component.SwitchPreference
import com.gumlaybeg.op.ui.utils.backToMain
import com.gumlaybeg.op.utils.rememberEnumPreference
import com.gumlaybeg.op.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlayerSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val (audioQuality, onAudioQualityChange) = rememberEnumPreference(
        AudioQualityKey,
        defaultValue = AudioQuality.AUTO
    )
    val (persistentQueue, onPersistentQueueChange) = rememberPreference(
        PersistentQueueKey,
        defaultValue = true
    )
    val (skipSilence, onSkipSilenceChange) = rememberPreference(
        SkipSilenceKey,
        defaultValue = false
    )
    val (audioNormalization, onAudioNormalizationChange) = rememberPreference(
        AudioNormalizationKey,
        defaultValue = true
    )
    val (autoLoadMore, onAutoLoadMoreChange) = rememberPreference(
        AutoLoadMoreKey,
        defaultValue = true
    )
    val (similarContentEnabled, similarContentEnabledChange) = rememberPreference(
        key = SimilarContent,
        defaultValue = true
    )
    val (autoSkipNextOnError, onAutoSkipNextOnErrorChange) = rememberPreference(
        AutoSkipNextOnErrorKey,
        defaultValue = false
    )
    val (stopMusicOnTaskClear, onStopMusicOnTaskClearChange) = rememberPreference(
        StopMusicOnTaskClearKey,
        defaultValue = false
    )

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.player_and_audio),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain
                    ) {
                        Icon(
                            painterResource(R.drawable.arrow_back),
                            contentDescription = null
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                    )
                )
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(4.dp))

            SettingsSection(
                title = stringResource(R.string.player),
                items = listOf(
                    {
                        EnumListPreference(
                            title = { Text(stringResource(R.string.audio_quality)) },
                            icon = { Icon(painterResource(R.drawable.graphic_eq), null) },
                            selectedValue = audioQuality,
                            onValueSelected = onAudioQualityChange,
                            valueText = {
                                when (it) {
                                    AudioQuality.AUTO -> stringResource(R.string.audio_quality_auto)
                                    AudioQuality.HIGH -> stringResource(R.string.audio_quality_high)
                                    AudioQuality.LOW -> stringResource(R.string.audio_quality_low)
                                }
                            },
                        )
                    },
                    {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.skip_silence)) },
                            icon = { Icon(painterResource(R.drawable.fast_forward), null) },
                            checked = skipSilence,
                            onCheckedChange = onSkipSilenceChange,
                        )
                    },
                    {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.audio_normalization)) },
                            icon = { Icon(painterResource(R.drawable.volume_up), null) },
                            checked = audioNormalization,
                            onCheckedChange = onAudioNormalizationChange,
                        )
                    },
                ),
            )

            SettingsSection(
                title = stringResource(R.string.queue),
                items = listOf(
                    {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.persistent_queue)) },
                            description = stringResource(R.string.persistent_queue_desc),
                            icon = { Icon(painterResource(R.drawable.queue_music), null) },
                            checked = persistentQueue,
                            onCheckedChange = onPersistentQueueChange,
                        )
                    },
                    {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.auto_load_more)) },
                            description = stringResource(R.string.auto_load_more_desc),
                            icon = { Icon(painterResource(R.drawable.playlist_add), null) },
                            checked = autoLoadMore,
                            onCheckedChange = onAutoLoadMoreChange,
                        )
                    },
                    {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.enable_similar_content)) },
                            description = stringResource(R.string.similar_content_desc),
                            icon = { Icon(painterResource(R.drawable.similar), null) },
                            checked = similarContentEnabled,
                            onCheckedChange = similarContentEnabledChange,
                        )
                    },
                    {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.auto_skip_next_on_error)) },
                            description = stringResource(R.string.auto_skip_next_on_error_desc),
                            icon = { Icon(painterResource(R.drawable.skip_next), null) },
                            checked = autoSkipNextOnError,
                            onCheckedChange = onAutoSkipNextOnErrorChange,
                        )
                    },
                ),
            )

            SettingsSection(
                title = stringResource(R.string.misc),
                items = listOf(
                    {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.stop_music_on_task_clear)) },
                            icon = { Icon(painterResource(R.drawable.clear_all), null) },
                            checked = stopMusicOnTaskClear,
                            onCheckedChange = onStopMusicOnTaskClearChange,
                        )
                    },
                ),
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}
