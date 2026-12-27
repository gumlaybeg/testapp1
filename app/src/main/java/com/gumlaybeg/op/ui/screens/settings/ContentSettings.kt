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
import androidx.compose.ui.text.capitalize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.toLowerCase
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.navigation.NavController
import com.gumlaybeg.op.LocalPlayerAwareWindowInsets
import com.gumlaybeg.op.NotificationPermissionPreference
import com.gumlaybeg.op.R
import com.gumlaybeg.op.constants.CountryCodeToName
import com.gumlaybeg.op.constants.LanguageCodeToName
import com.gumlaybeg.op.constants.PreferredLyricsProvider
import com.gumlaybeg.op.constants.QuickPicks
import com.gumlaybeg.op.constants.SYSTEM_DEFAULT
import com.gumlaybeg.op.ui.component.EditTextPreference
import com.gumlaybeg.op.ui.component.IconButton
import com.gumlaybeg.op.ui.component.LanguagePreference
import com.gumlaybeg.op.ui.component.ListPreference
import com.gumlaybeg.op.ui.component.SettingsSection
import com.gumlaybeg.op.ui.component.SliderPreference
import com.gumlaybeg.op.ui.component.SwitchPreference
import com.gumlaybeg.op.ui.utils.backToMain
import com.gumlaybeg.op.utils.rememberEnumPreference
import com.gumlaybeg.op.utils.rememberPreference
import java.net.Proxy

object PreferenceKeys {
    val ContentLanguageKey = stringPreferencesKey("content_language")
    val ContentCountryKey = stringPreferencesKey("content_country")
    val HideExplicitKey = booleanPreferencesKey("hide_explicit")
    val ProxyEnabledKey = booleanPreferencesKey("proxy_enabled")
    val ProxyTypeKey = stringPreferencesKey("proxy_type")
    val ProxyUrlKey = stringPreferencesKey("proxy_url")
    val TopSizeKey = stringPreferencesKey("top_size")
    val HistoryDurationKey = floatPreferencesKey("history_duration")
    val QuickPicksKey = stringPreferencesKey("quick_picks")
    val EnableKugouKey = booleanPreferencesKey("enable_kugou")
    val EnableLrcLibKey = booleanPreferencesKey("enable_lrclib")
    val PreferredLyricsProviderKey = stringPreferencesKey("preferred_lyrics_provider")
    val AppLanguageKey = stringPreferencesKey("app_language")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ContentSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val (contentLanguage, onContentLanguageChange) = rememberPreference(
        key = PreferenceKeys.ContentLanguageKey,
        defaultValue = "system"
    )
    val (contentCountry, onContentCountryChange) = rememberPreference(
        key = PreferenceKeys.ContentCountryKey,
        defaultValue = "system"
    )
    val (hideExplicit, onHideExplicitChange) = rememberPreference(
        key = PreferenceKeys.HideExplicitKey,
        defaultValue = false
    )
    val (proxyEnabled, onProxyEnabledChange) = rememberPreference(
        key = PreferenceKeys.ProxyEnabledKey,
        defaultValue = false
    )
    val (proxyType, onProxyTypeChange) = rememberEnumPreference(
        key = PreferenceKeys.ProxyTypeKey,
        defaultValue = Proxy.Type.HTTP
    )
    val (proxyUrl, onProxyUrlChange) = rememberPreference(
        key = PreferenceKeys.ProxyUrlKey,
        defaultValue = "host:port"
    )
    val (lengthTop, onLengthTopChange) = rememberPreference(
        key = PreferenceKeys.TopSizeKey,
        defaultValue = "50"
    )
    val (historyDuration, onHistoryDurationChange) = rememberPreference(
        key = PreferenceKeys.HistoryDurationKey,
        defaultValue = 30f
    )
    val (quickPicks, onQuickPicksChange) = rememberEnumPreference(
        key = PreferenceKeys.QuickPicksKey,
        defaultValue = QuickPicks.QUICK_PICKS
    )
    val (enableKugou, onEnableKugouChange) = rememberPreference(
        key = PreferenceKeys.EnableKugouKey,
        defaultValue = true
    )
    val (enableLrclib, onEnableLrclibChange) = rememberPreference(
        key = PreferenceKeys.EnableLrcLibKey,
        defaultValue = true
    )
    val (preferredProvider, onPreferredProviderChange) = rememberEnumPreference(
        key = PreferenceKeys.PreferredLyricsProviderKey,
        defaultValue = PreferredLyricsProvider.LRCLIB
    )

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.content),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                    ) {
                        Icon(
                            painterResource(R.drawable.arrow_back),
                            contentDescription = null,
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
                title = stringResource(R.string.general),
                items = listOf(
                    {
                        ListPreference(
                            title = { Text(stringResource(R.string.content_language)) },
                            icon = { Icon(painterResource(R.drawable.language), null) },
                            selectedValue = contentLanguage,
                            values = listOf(SYSTEM_DEFAULT) + LanguageCodeToName.keys.toList(),
                            valueText = {
                                LanguageCodeToName.getOrElse(it) { stringResource(R.string.system_default) }
                            },
                            onValueSelected = onContentLanguageChange,
                        )
                    },
                    {
                        ListPreference(
                            title = { Text(stringResource(R.string.content_country)) },
                            icon = { Icon(painterResource(R.drawable.location_on), null) },
                            selectedValue = contentCountry,
                            values = listOf(SYSTEM_DEFAULT) + CountryCodeToName.keys.toList(),
                            valueText = {
                                CountryCodeToName.getOrElse(it) { stringResource(R.string.system_default) }
                            },
                            onValueSelected = onContentCountryChange,
                        )
                    },
                    {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.hide_explicit)) },
                            icon = { Icon(painterResource(R.drawable.explicit), null) },
                            checked = hideExplicit,
                            onCheckedChange = onHideExplicitChange,
                        )
                    },
                    {
                        NotificationPermissionPreference()
                    },
                ),
            )

            SettingsSection(
                title = stringResource(R.string.app_language),
                items = listOf(
                    { LanguagePreference() },
                ),
            )

            SettingsSection(
                title = stringResource(R.string.proxy),
                items = buildList {
                    add {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.enable_proxy)) },
                            icon = { Icon(painterResource(R.drawable.wifi_proxy), null) },
                            checked = proxyEnabled,
                            onCheckedChange = onProxyEnabledChange,
                        )
                    }
                    if (proxyEnabled) {
                        add {
                            ListPreference(
                                title = { Text(stringResource(R.string.proxy_type)) },
                                icon = { Icon(painterResource(R.drawable.settings), null) },
                                selectedValue = proxyType,
                                values = listOf(Proxy.Type.HTTP, Proxy.Type.SOCKS),
                                valueText = { it.name },
                                onValueSelected = onProxyTypeChange,
                            )
                        }
                        add {
                            EditTextPreference(
                                title = { Text(stringResource(R.string.proxy_url)) },
                                icon = { Icon(painterResource(R.drawable.link), null) },
                                value = proxyUrl,
                                onValueChange = onProxyUrlChange,
                            )
                        }
                    }
                },
            )

            SettingsSection(
                title = stringResource(R.string.lyrics),
                items = listOf(
                    {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.enable_lrclib)) },
                            icon = { Icon(painterResource(R.drawable.lyrics), null) },
                            checked = enableLrclib,
                            onCheckedChange = onEnableLrclibChange,
                        )
                    },
                    {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.enable_kugou)) },
                            icon = { Icon(painterResource(R.drawable.lyrics), null) },
                            checked = enableKugou,
                            onCheckedChange = onEnableKugouChange,
                        )
                    },
                    {
                        ListPreference(
                            title = { Text(stringResource(R.string.set_first_lyrics_provider)) },
                            icon = { Icon(painterResource(R.drawable.lyrics), null) },
                            selectedValue = preferredProvider,
                            values = listOf(PreferredLyricsProvider.KUGOU, PreferredLyricsProvider.LRCLIB),
                            valueText = {
                                it.name.toLowerCase(androidx.compose.ui.text.intl.Locale.current)
                                    .capitalize(androidx.compose.ui.text.intl.Locale.current)
                            },
                            onValueSelected = onPreferredProviderChange,
                        )
                    },
                ),
            )

            SettingsSection(
                title = stringResource(R.string.misc),
                items = listOf(
                    {
                        EditTextPreference(
                            title = { Text(stringResource(R.string.top_length)) },
                            icon = { Icon(painterResource(R.drawable.trending_up), null) },
                            value = lengthTop,
                            isInputValid = { it.toIntOrNull()?.let { num -> num > 0 } == true },
                            onValueChange = onLengthTopChange,
                        )
                    },
                    {
                        ListPreference(
                            title = { Text(stringResource(R.string.set_quick_picks)) },
                            icon = { Icon(painterResource(R.drawable.home_outlined), null) },
                            selectedValue = quickPicks,
                            values = listOf(QuickPicks.QUICK_PICKS, QuickPicks.LAST_LISTEN),
                            valueText = {
                                when (it) {
                                    QuickPicks.QUICK_PICKS -> stringResource(R.string.quick_picks)
                                    QuickPicks.LAST_LISTEN -> stringResource(R.string.last_song_listened)
                                }
                            },
                            onValueSelected = onQuickPicksChange,
                        )
                    },
                    {
                        SliderPreference(
                            title = { Text(stringResource(R.string.history_duration)) },
                            icon = { Icon(painterResource(R.drawable.history), null) },
                            value = historyDuration,
                            onValueChange = onHistoryDurationChange,
                        )
                    },
                ),
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}
