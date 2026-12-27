package com.gumlaybeg.op

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.gumlaybeg.op.constants.AppBarHeight
import com.gumlaybeg.op.constants.DarkModeKey
import com.gumlaybeg.op.constants.DefaultOpenTabKey
import com.gumlaybeg.op.constants.DisableScreenshotKey
import com.gumlaybeg.op.constants.DynamicThemeKey
import com.gumlaybeg.op.constants.MiniPlayerHeight
import com.gumlaybeg.op.constants.NavigationBarHeight
import com.gumlaybeg.op.constants.PauseSearchHistoryKey
import com.gumlaybeg.op.constants.PureBlackKey
import com.gumlaybeg.op.constants.SearchSource
import com.gumlaybeg.op.constants.SearchSourceKey
import com.gumlaybeg.op.constants.SlimNavBarKey
import com.gumlaybeg.op.constants.StopMusicOnTaskClearKey
import com.gumlaybeg.op.db.MusicDatabase
import com.gumlaybeg.op.db.entities.SearchHistory
import com.gumlaybeg.op.extensions.toEnum
import com.gumlaybeg.op.innertube.YouTube
import com.gumlaybeg.op.innertube.models.WatchEndpoint
import com.gumlaybeg.op.playback.DownloadUtil
import com.gumlaybeg.op.playback.MusicService
import com.gumlaybeg.op.playback.MusicService.MusicBinder
import com.gumlaybeg.op.playback.PlayerConnection
import com.gumlaybeg.op.playback.queues.YouTubeQueue
import com.gumlaybeg.op.ui.component.AvatarDisplay
import com.gumlaybeg.op.ui.component.BottomSheetMenu
import com.gumlaybeg.op.ui.component.BottomSheetPage
import com.gumlaybeg.op.ui.component.LocalBottomSheetPageState
import com.gumlaybeg.op.ui.component.LocalMenuState
import com.gumlaybeg.op.ui.component.PreferenceEntry
import com.gumlaybeg.op.ui.component.TopSearch
import com.gumlaybeg.op.ui.component.rememberBottomSheetState
import com.gumlaybeg.op.ui.player.BottomSheetPlayer
import com.gumlaybeg.op.ui.screens.Screens
import com.gumlaybeg.op.ui.screens.navigationBuilder
import com.gumlaybeg.op.ui.screens.search.LocalSearchScreen
import com.gumlaybeg.op.ui.screens.search.OnlineSearchScreen
import com.gumlaybeg.op.ui.screens.settings.DarkMode
import com.gumlaybeg.op.ui.screens.settings.NavigationTab
import com.gumlaybeg.op.ui.theme.DefaultThemeColor
import com.gumlaybeg.op.ui.theme.YinLeTheme
import com.gumlaybeg.op.ui.theme.extractThemeColor
import com.gumlaybeg.op.ui.utils.appBarScrollBehavior
import com.gumlaybeg.op.ui.utils.resetHeightOffset
import com.gumlaybeg.op.utils.SyncUtils
import com.gumlaybeg.op.utils.Updater
import com.gumlaybeg.op.utils.dataStore
import com.gumlaybeg.op.utils.get
import com.gumlaybeg.op.utils.rememberEnumPreference
import com.gumlaybeg.op.utils.rememberPreference
import com.gumlaybeg.op.utils.reportException
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import kotlin.math.roundToInt

val LocalDatabase = staticCompositionLocalOf<MusicDatabase> { error("No database provided") }
val LocalDownloadUtil = staticCompositionLocalOf<DownloadUtil> { error("No download util provided") }
val LocalPlayerAwareWindowInsets = compositionLocalOf<WindowInsets> { error("No player insets provided") }
val LocalPlayerConnection = compositionLocalOf<PlayerConnection?> { error("No player connection provided") }
val LocalSyncUtils = staticCompositionLocalOf<SyncUtils> { error("No sync utils provided") }

@Composable
fun NotificationPermissionPreference() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    PreferenceEntry(
        title = { Text("Notifications") },
        description = if (hasPermission) {
            "Playback & download notifications enabled"
        } else {
            "Tap to allow playback & download notifications"
        },
        icon = {
            Icon(
                painter = painterResource(
                    if (hasPermission) R.drawable.notification_on else R.drawable.notification_off
                ),
                contentDescription = null,
            )
        },
        onClick = {
            if (hasPermission) {
                runCatching {
                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                    context.startActivity(intent)
                }.onFailure {
                    Toast.makeText(
                        context,
                        context.getString(R.string.open_app_settings_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } else {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
    )
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var downloadUtil: DownloadUtil

    @Inject
    lateinit var syncUtils: SyncUtils

    private var playerConnection by mutableStateOf<PlayerConnection?>(null)
    private var isServiceBound = false
    private var navControllerRef: NavHostController? = null
    private var pendingIntent: Intent? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? MusicBinder ?: return
            playerConnection = PlayerConnection(
                context = this@MainActivity,
                binder = binder,
                database = database,
                scope = lifecycleScope,
            )
            pendingIntent?.let {
                handleIntent(it)
                pendingIntent = null
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            playerConnection?.dispose()
            playerConnection = null
        }
    }

    override fun onStart() {
        super.onStart()
        val intent = Intent(this, MusicService::class.java)
        isServiceBound = bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    override fun onStop() {
        if (isServiceBound) {
            runCatching { unbindService(serviceConnection) }
            isServiceBound = false
        }
        if (dataStore[StopMusicOnTaskClearKey] == true && isFinishing) {
            stopService(Intent(this, MusicService::class.java))
        }
        super.onStop()
    }

    override fun onDestroy() {
        playerConnection?.dispose()
        playerConnection = null
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (navControllerRef != null && playerConnection != null) {
            handleIntent(intent)
        } else {
            pendingIntent = intent
        }
    }

    @SuppressLint("NewApi")
    @OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        pendingIntent = intent

        lifecycleScope.launch {
            dataStore.data
                .map { it[DisableScreenshotKey] ?: false }
                .distinctUntilChanged()
                .collect { disableScreenshot ->
                    if (disableScreenshot) {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE,
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
        }

        setContent {
            val context = LocalContext.current
            val view = LocalView.current
            val density = LocalDensity.current
            val focusManager = LocalFocusManager.current
            val coroutineScope = rememberCoroutineScope()

            val darkMode by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
            val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
            val dynamicTheme by rememberPreference(DynamicThemeKey, defaultValue = true)
            val slimNav by rememberPreference(SlimNavBarKey, defaultValue = false)
            val pauseSearchHistory by rememberPreference(PauseSearchHistoryKey, defaultValue = false)
            var searchSource by rememberEnumPreference(SearchSourceKey, defaultValue = SearchSource.ONLINE)

            val initialTab = remember {
                dataStore[DefaultOpenTabKey].toEnum(NavigationTab.HOME)
            }
            val startDestination = remember(initialTab) {
                when (initialTab) {
                    NavigationTab.HOME -> Screens.Home.route
                    NavigationTab.EXPLORE -> Screens.Explore.route
                    NavigationTab.LIBRARY -> Screens.Library.route
                }
            }

            val isSystemInDark = isSystemInDarkTheme()
            val useDarkTheme = remember(darkMode, isSystemInDark) {
                when (darkMode) {
                    DarkMode.ON -> true
                    DarkMode.OFF -> false
                    DarkMode.AUTO -> isSystemInDark
                }
            }

            SideEffect {
                val windowInsetsController = WindowCompat.getInsetsController(window, view)
                windowInsetsController.isAppearanceLightStatusBars = !useDarkTheme
                windowInsetsController.isAppearanceLightNavigationBars = !useDarkTheme
            }

            var themeColor by remember { mutableStateOf(DefaultThemeColor) }
            val currentMediaMetadata by (playerConnection?.mediaMetadata?.collectAsState()
                ?: remember { mutableStateOf(null) })

            LaunchedEffect(dynamicTheme, currentMediaMetadata?.thumbnailUrl) {
                if (!dynamicTheme) {
                    themeColor = DefaultThemeColor
                    return@LaunchedEffect
                }
                val thumbnailUrl = currentMediaMetadata?.thumbnailUrl
                if (thumbnailUrl.isNullOrBlank()) {
                    themeColor = DefaultThemeColor
                    return@LaunchedEffect
                }
                val extracted = withContext(Dispatchers.IO) {
                    runCatching {
                        val loader = ImageLoader(context)
                        val request = ImageRequest.Builder(context)
                            .data(thumbnailUrl)
                            .allowHardware(false)
                            .build()
                        val result = loader.execute(request) as? SuccessResult
                        (result?.drawable as? BitmapDrawable)?.bitmap?.extractThemeColor()
                    }.getOrNull()
                }
                if (extracted != null) {
                    themeColor = extracted
                }
            }

            var latestVersionName by rememberSaveable { mutableStateOf(BuildConfig.VERSION_NAME) }
            LaunchedEffect(Unit) {
                Updater.getLatestVersionName().onSuccess { version ->
                    latestVersionName = version
                }
            }

            YinLeTheme(
                darkTheme = useDarkTheme,
                pureBlack = pureBlack,
                expressive = true,
                themeColor = themeColor,
            ) {
                val navController = rememberNavController()
                navControllerRef = navController
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                val currentRoute = currentDestination?.route

                var searchBarActive by rememberSaveable { mutableStateOf(false) }
                var searchQuery by rememberSaveable(stateSaver = TextFieldValue.Saver) {
                    mutableStateOf(TextFieldValue(""))
                }
                val searchFocusRequester = remember { FocusRequester() }

                val menuState = LocalMenuState.current
                val bottomSheetPageState = LocalBottomSheetPageState.current

                val mainRoutes = remember { Screens.MainScreens.map { it.route } }
                val inMainTab = currentRoute in mainRoutes
                val shouldShowSearchBar = remember(inMainTab, currentRoute) {
                    inMainTab || currentRoute?.startsWith("search/") == true
                }
                val shouldShowNavigationBar = remember(inMainTab, searchBarActive) {
                    inMainTab && !searchBarActive
                }

                LaunchedEffect(currentRoute) {
                    if (currentRoute?.startsWith("search/") == true) {
                        val encodedQuery = navBackStackEntry?.arguments?.getString("query").orEmpty()
                        val decoded = runCatching {
                            URLDecoder.decode(encodedQuery, StandardCharsets.UTF_8.name())
                        }.getOrDefault(encodedQuery)
                        searchQuery = TextFieldValue(decoded, TextRange(decoded.length))
                    } else if (inMainTab && !searchBarActive) {
                        searchQuery = TextFieldValue("")
                    }
                }

                val onSearchSubmit: (String) -> Unit = { rawQuery ->
                    val trimmed = rawQuery.trim()
                    if (trimmed.isNotEmpty()) {
                        searchBarActive = false
                        focusManager.clearFocus()
                        if (!pauseSearchHistory) {
                            database.query {
                                insert(SearchHistory(query = trimmed))
                            }
                        }
                        navController.navigate("search/${Uri.encode(trimmed)}") {
                            launchSingleTop = true
                        }
                    }
                }

                val scrollBehavior = appBarScrollBehavior(
                    canScroll = { currentRoute !in mainRoutes }
                )

                LaunchedEffect(currentRoute) {
                    scrollBehavior.state.resetHeightOffset()
                }

                LaunchedEffect(playerConnection) {
                    if (playerConnection != null) {
                        pendingIntent?.let {
                            handleIntent(it)
                            pendingIntent = null
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                ) {
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxSize(),
                    ) {
                    val navBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    val effectiveNavBarHeight = if (shouldShowNavigationBar) {
                        (if (slimNav) 64.dp else NavigationBarHeight) + navBarBottomPadding
                    } else {
                        0.dp
                    }

                    val playerBottomSheetState = rememberBottomSheetState(
                        dismissedBound = 0.dp,
                        collapsedBound = MiniPlayerHeight + effectiveNavBarHeight,
                        expandedBound = maxHeight,
                    )

                    LaunchedEffect(currentMediaMetadata, playerBottomSheetState.isDismissed) {
                        if (currentMediaMetadata == null && !playerBottomSheetState.isDismissed) {
                            playerBottomSheetState.dismiss()
                        } else if (currentMediaMetadata != null && playerBottomSheetState.isDismissed) {
                            playerBottomSheetState.collapseSoft()
                        }
                    }

                    val playerAwareBottomInset = remember(
                        effectiveNavBarHeight,
                        navBarBottomPadding,
                        playerBottomSheetState.isDismissed,
                    ) {
                        val contentBottom = when {
                            !playerBottomSheetState.isDismissed -> MiniPlayerHeight + effectiveNavBarHeight
                            shouldShowNavigationBar -> effectiveNavBarHeight
                            else -> navBarBottomPadding
                        }
                        WindowInsets(bottom = contentBottom)
                    }

                    val systemBarsTopAndHorizontal = WindowInsets.systemBars.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Top
                    )
                    val playerAwareWindowInsets = remember(systemBarsTopAndHorizontal, playerAwareBottomInset) {
                        systemBarsTopAndHorizontal
                            .add(WindowInsets(top = AppBarHeight))
                            .add(playerAwareBottomInset)
                    }

                    CompositionLocalProvider(
                        LocalDatabase provides database,
                        LocalDownloadUtil provides downloadUtil,
                        LocalSyncUtils provides syncUtils,
                        LocalPlayerConnection provides playerConnection,
                        LocalPlayerAwareWindowInsets provides playerAwareWindowInsets,
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = startDestination,
                            contentAlignment = Alignment.TopStart,
                            enterTransition = { fadeIn() },
                            exitTransition = { fadeOut() },
                            popEnterTransition = { fadeIn() },
                            popExitTransition = { fadeOut() },
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            navigationBuilder(
                                navController = navController,
                                scrollBehavior = scrollBehavior,
                                latestVersionName = latestVersionName,
                            )
                        }

                        if (shouldShowSearchBar && (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)) {
                            TopSearch(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                onSearch = onSearchSubmit,
                                active = searchBarActive,
                                onActiveChange = { active ->
                                    searchBarActive = active
                                    if (!active) {
                                        focusManager.clearFocus()
                                    }
                                },
                                placeholder = {
                                    Text(
                                        text = stringResource(
                                            if (searchSource == SearchSource.ONLINE) {
                                                R.string.search_yt_music
                                            } else {
                                                R.string.search_library
                                            }
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                leadingIcon = {
                                    IconButton(
                                        onClick = {
                                            when {
                                                searchBarActive -> {
                                                    searchBarActive = false
                                                    focusManager.clearFocus()
                                                }
                                                currentRoute?.startsWith("search/") == true -> {
                                                    navController.navigateUp()
                                                }
                                                else -> {
                                                    searchBarActive = true
                                                    searchFocusRequester.requestFocus()
                                                }
                                            }
                                        },
                                    ) {
                                        Icon(
                                            painter = painterResource(
                                                if (searchBarActive || currentRoute?.startsWith("search/") == true) {
                                                    R.drawable.arrow_back
                                                } else {
                                                    R.drawable.search
                                                }
                                            ),
                                            contentDescription = null,
                                        )
                                    }
                                },
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (searchBarActive) {
                                            if (searchQuery.text.isNotEmpty()) {
                                                IconButton(onClick = { searchQuery = TextFieldValue("") }) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.close),
                                                        contentDescription = null,
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    searchSource = searchSource.toggle()
                                                },
                                            ) {
                                                Icon(
                                                    painter = painterResource(
                                                        if (searchSource == SearchSource.ONLINE) {
                                                            R.drawable.language
                                                        } else {
                                                            R.drawable.library_music
                                                        }
                                                    ),
                                                    contentDescription = null,
                                                )
                                            }
                                        } else if (inMainTab) {
                                            IconButton(onClick = { navController.navigate("settings") }) {
                                                BadgedBox(
                                                    badge = {
                                                        val hasUpdate = latestVersionName.removePrefix("v")
                                                            .trim()
                                                            .let { it.isNotBlank() && it != BuildConfig.VERSION_NAME }
                                                        if (hasUpdate) {
                                                            Badge()
                                                        }
                                                    },
                                                ) {
                                                    AvatarDisplay(
                                                        size = 28.dp,
                                                        modifier = Modifier.clip(CircleShape),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                                focusRequester = searchFocusRequester,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(
                                            bottom = with(density) {
                                                if (!playerBottomSheetState.isDismissed) {
                                                    MiniPlayerHeight
                                                } else {
                                                    0.dp
                                                }
                                            }
                                        ),
                                ) {
                                    when (searchSource) {
                                        SearchSource.LOCAL -> LocalSearchScreen(
                                            query = searchQuery.text,
                                            navController = navController,
                                            onDismiss = {
                                                searchBarActive = false
                                                focusManager.clearFocus()
                                            },
                                            pureBlack = pureBlack && useDarkTheme,
                                        )

                                        SearchSource.ONLINE -> OnlineSearchScreen(
                                            query = searchQuery.text,
                                            onQueryChange = { searchQuery = it },
                                            navController = navController,
                                            onSearch = onSearchSubmit,
                                            onDismiss = {
                                                searchBarActive = false
                                                focusManager.clearFocus()
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        BottomSheetPlayer(
                            state = playerBottomSheetState,
                            navController = navController,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )

                        AnimatedVisibility(
                            visible = shouldShowNavigationBar && !playerBottomSheetState.isExpanded,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .offset {
                                    val progressOffset = with(density) {
                                        val hidePx = (effectiveNavBarHeight).toPx() * playerBottomSheetState.progress.coerceIn(0f, 1f)
                                        IntOffset(0, hidePx.roundToInt())
                                    }
                                    progressOffset
                                },
                        ) {
                            ShortNavigationBar(
                                containerColor = if (pureBlack && useDarkTheme) {
                                    Color.Black
                                } else {
                                    ShortNavigationBarDefaults.containerColor
                                },
                            ) {
                                Screens.MainScreens.forEach { screen ->
                                    val selected = currentDestination?.hierarchy?.any {
                                        it.route == screen.route
                                    } == true
                                    ShortNavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (selected) {
                                                navController.currentBackStackEntry?.savedStateHandle
                                                    ?.set("scrollToTop", true)
                                            } else {
                                                navController.navigate(screen.route) {
                                                    popUpTo(navController.graph.startDestinationId) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                painter = painterResource(
                                                    if (selected) screen.iconIdActive else screen.iconIdInactive
                                                ),
                                                contentDescription = stringResource(screen.titleId),
                                            )
                                        },
                                        label = if (!slimNav) {
                                            {
                                                Text(
                                                    text = stringResource(screen.titleId),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                    )
                                }
                            }
                        }

                        BottomSheetMenu(
                            modifier = Modifier.align(Alignment.BottomCenter),
                            state = menuState,
                        )

                        BottomSheetPage(
                            modifier = Modifier.align(Alignment.BottomCenter),
                            state = bottomSheetPageState,
                        )
                    }
                    }
                }
            }
        }
    }

    private fun handleIntent(intent: Intent) {
        val navController = navControllerRef ?: return
        val uri: Uri = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data ?: return
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)?.toUri() ?: return
            else -> return
        }

        val scheme = uri.scheme?.lowercase()
        val host = uri.host?.lowercase()

        when {
            scheme == "vnd.youtube" || scheme == "vnd.youtube.launch" -> {
                val videoId = uri.schemeSpecificPart?.substringBefore("?")?.trim('/')
                if (!videoId.isNullOrBlank()) {
                    playVideoById(videoId)
                }
            }

            host == "youtu.be" -> {
                val videoId = uri.pathSegments.firstOrNull()
                if (!videoId.isNullOrBlank()) {
                    playVideoById(videoId)
                }
            }

            host in setOf("youtube.com", "m.youtube.com", "www.youtube.com", "music.youtube.com") -> {
                val path = uri.path.orEmpty()
                when {
                    path.startsWith("/watch") || path.startsWith("/v/") || path.startsWith("/embed/") -> {
                        val videoId = uri.getQueryParameter("v") ?: uri.lastPathSegment
                        val playlistId = uri.getQueryParameter("list")
                        if (!videoId.isNullOrBlank()) {
                            playVideoById(videoId)
                        } else if (!playlistId.isNullOrBlank()) {
                            navigateToPlaylistOrAlbum(navController, playlistId)
                        }
                    }

                    path.startsWith("/playlist") -> {
                        val playlistId = uri.getQueryParameter("list")
                        if (!playlistId.isNullOrBlank()) {
                            navigateToPlaylistOrAlbum(navController, playlistId)
                        }
                    }

                    path.startsWith("/channel/") || path.startsWith("/c/") || path.startsWith("/user/") -> {
                        val channelId = uri.lastPathSegment
                        if (!channelId.isNullOrBlank()) {
                            navController.navigate("artist/$channelId")
                        }
                    }

                    path.startsWith("/browse/") -> {
                        val browseId = uri.lastPathSegment
                        if (!browseId.isNullOrBlank()) {
                            when {
                                browseId.startsWith("MPREb_") -> navController.navigate("album/$browseId")
                                browseId.startsWith("UC") -> navController.navigate("artist/$browseId")
                                browseId.startsWith("VL") -> navController.navigate("online_playlist/${browseId.removePrefix("VL")}")
                                else -> navController.navigate("youtube_browse/$browseId")
                            }
                        }
                    }

                    path.startsWith("/search") -> {
                        val query = uri.getQueryParameter("q") ?: uri.getQueryParameter("query")
                        if (!query.isNullOrBlank()) {
                            navController.navigate("search/${Uri.encode(query)}")
                        }
                    }
                }
            }
        }
    }

    private fun navigateToPlaylistOrAlbum(navController: NavHostController, listId: String) {
        if (listId.startsWith("OLAK5uy_")) {
            lifecycleScope.launch(Dispatchers.IO) {
                YouTube.albumSongs(listId).onSuccess { songs ->
                    songs.firstOrNull()?.album?.id?.let { albumId ->
                        withContext(Dispatchers.Main) {
                            navController.navigate("album/$albumId")
                        }
                    }
                }.onFailure {
                    withContext(Dispatchers.Main) {
                        navController.navigate("online_playlist/$listId")
                    }
                }
            }
        } else {
            navController.navigate("online_playlist/$listId")
        }
    }

    private fun playVideoById(videoId: String) {
        val connection = playerConnection ?: return
        lifecycleScope.launch(Dispatchers.IO) {
            YouTube.queue(listOf(videoId)).onSuccess { songs ->
                val song = songs.firstOrNull()
                withContext(Dispatchers.Main) {
                    if (song != null) {
                        connection.playQueue(
                            YouTubeQueue(
                                endpoint = WatchEndpoint(videoId = song.id),
                                preloadItem = com.gumlaybeg.op.models.MediaMetadata(
                                    id = song.id,
                                    title = song.title,
                                    artists = song.artists.map {
                                        com.gumlaybeg.op.models.MediaMetadata.Artist(
                                            id = it.id,
                                            name = it.name,
                                        )
                                    },
                                    duration = song.duration ?: -1,
                                    thumbnailUrl = song.thumbnail,
                                    album = song.album?.let {
                                        com.gumlaybeg.op.models.MediaMetadata.Album(
                                            id = it.id,
                                            title = it.name,
                                        )
                                    },
                                    explicit = song.explicit,
                                    setVideoId = song.setVideoId,
                                ),
                            )
                        )
                    } else {
                        connection.playQueue(YouTubeQueue(WatchEndpoint(videoId = videoId)))
                    }
                }
            }.onFailure {
                reportException(it)
                withContext(Dispatchers.Main) {
                    connection.playQueue(YouTubeQueue(WatchEndpoint(videoId = videoId)))
                }
            }
        }
    }
}
