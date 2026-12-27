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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.gumlaybeg.op.App.Companion.forgetAccount
import com.gumlaybeg.op.LocalPlayerAwareWindowInsets
import com.gumlaybeg.op.R
import com.gumlaybeg.op.constants.AccountChannelHandleKey
import com.gumlaybeg.op.constants.AccountEmailKey
import com.gumlaybeg.op.constants.AccountNameKey
import com.gumlaybeg.op.constants.DataSyncIdKey
import com.gumlaybeg.op.constants.InnerTubeCookieKey
import com.gumlaybeg.op.constants.UseLoginForBrowse
import com.gumlaybeg.op.constants.VisitorDataKey
import com.gumlaybeg.op.constants.YtmSyncKey
import com.gumlaybeg.op.innertube.YouTube
import com.gumlaybeg.op.innertube.utils.parseCookieString
import com.gumlaybeg.op.ui.component.IconButton
import com.gumlaybeg.op.ui.component.InfoLabel
import com.gumlaybeg.op.ui.component.PreferenceEntry
import com.gumlaybeg.op.ui.component.SettingsSection
import com.gumlaybeg.op.ui.component.SwitchPreference
import com.gumlaybeg.op.ui.component.TextFieldDialog
import com.gumlaybeg.op.ui.utils.backToMain
import com.gumlaybeg.op.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AccountSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current

    val (accountName, onAccountNameChange) = rememberPreference(AccountNameKey, "")
    val (accountEmail, onAccountEmailChange) = rememberPreference(AccountEmailKey, "")
    val (accountChannelHandle, onAccountChannelHandleChange) = rememberPreference(
        AccountChannelHandleKey,
        ""
    )
    val (innerTubeCookie, onInnerTubeCookieChange) = rememberPreference(InnerTubeCookieKey, "")
    val (visitorData, onVisitorDataChange) = rememberPreference(VisitorDataKey, "")
    val (dataSyncId, onDataSyncIdChange) = rememberPreference(DataSyncIdKey, "")

    val isLoggedIn = remember(innerTubeCookie) {
        innerTubeCookie.isNotEmpty() && "SAPISID" in parseCookieString(innerTubeCookie)
    }

    val getAccountDisplayName = remember(accountName, accountEmail, accountChannelHandle, isLoggedIn) {
        when {
            !isLoggedIn -> ""
            accountName.isNotBlank() -> accountName
            accountEmail.isNotBlank() -> accountEmail.substringBefore("@")
            accountChannelHandle.isNotBlank() -> accountChannelHandle
            else -> "Account"
        }
    }

    val getAccountDescription = remember(accountEmail, accountChannelHandle, isLoggedIn) {
        when {
            !isLoggedIn -> null
            accountEmail.isNotBlank() -> accountEmail
            accountChannelHandle.isNotBlank() -> accountChannelHandle
            else -> null
        }
    }

    val (useLoginForBrowse, onUseLoginForBrowseChange) = rememberPreference(UseLoginForBrowse, true)
    val (ytmSync, onYtmSyncChange) = rememberPreference(YtmSyncKey, defaultValue = true)

    var showToken by remember { mutableStateOf(false) }
    var showTokenEditor by remember { mutableStateOf(false) }

    if (showTokenEditor) {
        val text =
            "***INNERTUBE COOKIE*** =${innerTubeCookie}\n\n***VISITOR DATA*** =${visitorData}\n\n***DATASYNC ID*** =${dataSyncId}\n\n***ACCOUNT NAME*** =${accountName}\n\n***ACCOUNT EMAIL*** =${accountEmail}\n\n***ACCOUNT CHANNEL HANDLE*** =${accountChannelHandle}"
        TextFieldDialog(
            modifier = Modifier,
            initialTextFieldValue = TextFieldValue(text),
            onDone = { data ->
                data.split("\n").forEach {
                    when {
                        it.startsWith("***INNERTUBE COOKIE*** =") ->
                            onInnerTubeCookieChange(it.substringAfter("***INNERTUBE COOKIE*** =").trim())
                        it.startsWith("***VISITOR DATA*** =") ->
                            onVisitorDataChange(it.substringAfter("***VISITOR DATA*** =").trim())
                        it.startsWith("***DATASYNC ID*** =") ->
                            onDataSyncIdChange(it.substringAfter("***DATASYNC ID*** =").trim())
                        it.startsWith("***ACCOUNT NAME*** =") ->
                            onAccountNameChange(it.substringAfter("***ACCOUNT NAME*** =").trim())
                        it.startsWith("***ACCOUNT EMAIL*** =") ->
                            onAccountEmailChange(it.substringAfter("***ACCOUNT EMAIL*** =").trim())
                        it.startsWith("***ACCOUNT CHANNEL HANDLE*** =") ->
                            onAccountChannelHandleChange(it.substringAfter("***ACCOUNT CHANNEL HANDLE*** =").trim())
                    }
                }
            },
            onDismiss = { showTokenEditor = false },
            singleLine = false,
            maxLines = 20,
            isInputValid = { input ->
                input.isNotEmpty() &&
                    try {
                        val cookieLine = input.lines()
                            .find { it.startsWith("***INNERTUBE COOKIE*** =") }
                        if (cookieLine != null) {
                            val cookie = cookieLine.substringAfter("***INNERTUBE COOKIE*** =").trim()
                            cookie.isEmpty() || "SAPISID" in parseCookieString(cookie)
                        } else {
                            false
                        }
                    } catch (_: Exception) {
                        false
                    }
            },
            extraContent = {
                InfoLabel(text = stringResource(R.string.token_adv_login_description))
            },
        )
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.account),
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
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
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
                title = stringResource(R.string.google),
                items = buildList {
                    add {
                        PreferenceEntry(
                            title = {
                                Text(
                                    if (isLoggedIn) {
                                        getAccountDisplayName.takeIf { it.isNotBlank() }
                                            ?: stringResource(R.string.login)
                                    } else {
                                        stringResource(R.string.login)
                                    }
                                )
                            },
                            description = if (isLoggedIn) getAccountDescription else null,
                            icon = { Icon(painterResource(R.drawable.login), null) },
                            trailingContent = {
                                if (isLoggedIn) {
                                    OutlinedButton(onClick = {
                                        onInnerTubeCookieChange("")
                                        onAccountNameChange("")
                                        onAccountEmailChange("")
                                        onAccountChannelHandleChange("")
                                        onVisitorDataChange("")
                                        onDataSyncIdChange("")
                                        forgetAccount(context)
                                    }) {
                                        Text(stringResource(R.string.logout))
                                    }
                                } else {
                                    Icon(
                                        painter = painterResource(R.drawable.chevron_right),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                            onClick = { if (!isLoggedIn) navController.navigate("login") },
                        )
                    }
                    add {
                        PreferenceEntry(
                            title = {
                                if (!isLoggedIn) {
                                    Text(stringResource(R.string.advanced_login))
                                } else if (showToken) {
                                    Text(stringResource(R.string.token_shown))
                                } else {
                                    Text(stringResource(R.string.token_hidden))
                                }
                            },
                            icon = { Icon(painterResource(R.drawable.token), null) },
                            trailingContent = {
                                Icon(
                                    painter = painterResource(R.drawable.chevron_right),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            onClick = {
                                if (!isLoggedIn) {
                                    showTokenEditor = true
                                } else if (!showToken) {
                                    showToken = true
                                } else {
                                    showTokenEditor = true
                                }
                            },
                        )
                    }
                    if (isLoggedIn) {
                        add {
                            SwitchPreference(
                                title = { Text(stringResource(R.string.use_login_for_browse)) },
                                description = stringResource(R.string.use_login_for_browse_desc),
                                icon = { Icon(painterResource(R.drawable.person), null) },
                                checked = useLoginForBrowse,
                                onCheckedChange = {
                                    YouTube.useLoginForBrowse = it
                                    onUseLoginForBrowseChange(it)
                                },
                            )
                        }
                        add {
                            SwitchPreference(
                                title = { Text(stringResource(R.string.ytm_sync)) },
                                icon = { Icon(painterResource(R.drawable.cached), null) },
                                checked = ytmSync,
                                onCheckedChange = onYtmSyncChange,
                                isEnabled = isLoggedIn,
                            )
                        }
                    }
                },
            )

            SettingsSection(
                title = stringResource(R.string.discord),
                items = listOf(
                    {
                        PreferenceEntry(
                            title = { Text(stringResource(R.string.discord_integration)) },
                            icon = { Icon(painterResource(R.drawable.discord), null) },
                            trailingContent = {
                                Icon(
                                    painter = painterResource(R.drawable.chevron_right),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            onClick = { navController.navigate("settings/discord") },
                        )
                    },
                ),
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}