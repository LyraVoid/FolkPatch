package me.bmax.apatch.ui

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import android.content.SharedPreferences
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import me.bmax.apatch.ui.theme.DisplaySettings
import me.bmax.apatch.APApplication
import me.bmax.apatch.BuildConfig
import me.bmax.apatch.ui.navigation.BottomBarDestination
import me.bmax.apatch.util.rememberBoolPref
import me.bmax.apatch.ui.viewmodel.SuperUserViewModel
import me.bmax.apatch.ui.theme.APatchThemeWithBackground
import me.bmax.apatch.ui.theme.BackgroundConfig
import androidx.compose.material3.MaterialTheme
import me.bmax.apatch.util.ui.LocalSnackbarHost
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import me.bmax.apatch.R
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import me.bmax.apatch.util.UpdateChecker
import me.bmax.apatch.ui.component.DebugBuildRibbon
import me.bmax.apatch.ui.component.UpdateDialog
import me.bmax.apatch.ui.theme.ThemeManager
import me.bmax.apatch.ui.theme.tokens.FolkTheme
import me.bmax.apatch.ui.component.rememberLoadingDialog
import me.bmax.apatch.ui.navigation.BottomBar
import me.bmax.apatch.ui.navigation.NavigationRailBar
import me.bmax.apatch.ui.navigation.LocalScrollState
import me.bmax.apatch.ui.navigation.LocalBottomBarVisible
import me.bmax.apatch.ui.navigation.LocalIsFloatingNavMode
import me.bmax.apatch.ui.navigation.ScrollState
import me.bmax.apatch.ui.screen.settings.LocalSettingsAvailability
import me.bmax.apatch.ui.screen.settings.rememberSettingsAvailability
import me.bmax.apatch.ui.navigation.rememberScrollConnection
import me.bmax.apatch.ui.navigation.AppNavDisplay
import me.bmax.apatch.ui.navigation.Route
import me.bmax.apatch.ui.navigation.visibleBottomDestinations
import me.bmax.apatch.ui.navigation.mainTabs
import me.bmax.apatch.ui.navigation.rememberNavigator
import me.bmax.apatch.ui.component.folk.LocalNavOriginState
import me.bmax.apatch.ui.component.folk.rememberNavOriginState
import me.bmax.apatch.ui.component.folk.trackNavPointer
import me.bmax.apatch.ui.theme.tokens.LocalFolkWallpaperTokens
import me.bmax.apatch.util.ui.navBarLiquefiable
import me.bmax.apatch.util.ui.rememberNavBarGlassLiquidState
import me.bmax.apatch.util.ui.isRealTimeBlurAvailable
import me.bmax.apatch.ui.navigation.useNavigationRail
import me.bmax.apatch.ui.component.security.AppLockGate
import me.bmax.apatch.ui.component.security.AuthenticationHost
import me.bmax.apatch.ui.component.security.LocalAppAuthenticator
import me.bmax.apatch.ui.component.security.rememberAuthenticationSession
import me.bmax.apatch.ui.component.security.LocalAppUnlocked

@Composable
fun MainActivityContent(activity: MainActivity) {
val navOriginState = rememberNavOriginState()
val navigator = rememberNavigator(navOriginState)
val authenticationSession = rememberAuthenticationSession(activity, me.bmax.apatch.apApp.securityRepository)
val prefs = APApplication.sharedPreferences
var layoutVariant by remember {
    mutableStateOf(LayoutVariant.fromValue(prefs.getString("layout_variant", LayoutVariant.M3E)))
}

DisposableEffect(Unit) {
    val listener = SharedPreferences.OnSharedPreferenceChangeListener { sharedPreferences, key ->
        if (key == "layout_variant") {
            layoutVariant = LayoutVariant.fromValue(
                sharedPreferences.getString("layout_variant", LayoutVariant.M3E)
            )
        }
    }
    prefs.registerOnSharedPreferenceChangeListener(listener)
    onDispose {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }
}

val snackBarHostState = remember { SnackbarHostState() }

LaunchedEffect(Unit) {
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        me.bmax.apatch.sui.SuiPermissionHost.register(activity)
    }
}
me.bmax.apatch.ui.screen.sui.SuiPermissionRequestDialog()
LaunchedEffect(Unit) {
    if (SuperUserViewModel.apps.isEmpty()) {
        SuperUserViewModel().fetchAppList()
    }
}


LaunchedEffect(Unit) {
    me.bmax.apatch.util.AppData.DataRefreshManager.ensureCountsLoaded()
    
    val badgePrefs = APApplication.sharedPreferences
    var lastEnableSuperUser = badgePrefs.getBoolean("badge_superuser", true)
    var lastEnableApm = badgePrefs.getBoolean("badge_apm", true)
    var lastEnableKernel = badgePrefs.getBoolean("badge_kernel", true)

    while (isActive) {
        val enableSuperUser = badgePrefs.getBoolean("badge_superuser", true)
        val enableApm = badgePrefs.getBoolean("badge_apm", true)
        val enableKernel = badgePrefs.getBoolean("badge_kernel", true)
        val forceRefresh =
            (!lastEnableSuperUser && enableSuperUser) ||
            (!lastEnableApm && enableApm) ||
            (!lastEnableKernel && enableKernel)

        lastEnableSuperUser = enableSuperUser
        lastEnableApm = enableApm
        lastEnableKernel = enableKernel

        // Always refresh counts for UI components, badge settings only control display
        try {
            me.bmax.apatch.util.AppData.DataRefreshManager.ensureCountsLoaded(force = forceRefresh)
        } catch (e: Exception) {
            android.util.Log.e("BadgeCount", "Failed to refresh badge data", e)
        }

        delay(3000L)
    }
}

val systemDensity = LocalDensity.current
val pageScale = DisplaySettings.pageScale
val displayDensity = remember(systemDensity, pageScale) {
    Density(systemDensity.density * pageScale, systemDensity.fontScale)
}
CompositionLocalProvider(
    LocalDensity provides displayDensity,
    LocalLayoutVariant provides layoutVariant,
    LocalNavOriginState provides navOriginState,
    LocalSettingsAvailability provides rememberSettingsAvailability(),
    LocalAppAuthenticator provides authenticationSession.authenticator,
) {
    APatchThemeWithBackground(
        backStack = navigator.backStack,
    ) {
    val gate: @Composable (@Composable () -> Unit) -> Unit = if (activity.skipStartupAuthenticationForShare) {
        { content -> content() }
    } else {
        { content -> AppLockGate(authenticationSession, onCancel = { activity.finish() }) { content() } }
    }
    androidx.compose.runtime.SideEffect {
        me.bmax.apatch.ui.component.security.AppAuthGate.attach(authenticationSession.authenticator)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { me.bmax.apatch.ui.component.security.AppAuthGate.attach(null) }
    }
    var startupSoundPlayed by remember { mutableStateOf(false) }
    val appUnlocked = LocalAppUnlocked.current || activity.skipStartupAuthenticationForShare
    LaunchedEffect(appUnlocked) {
        if (appUnlocked && !startupSoundPlayed) {
            startupSoundPlayed = true
            me.bmax.apatch.util.SoundEffectManager.playStartup(activity)
        }
    }
    gate {
    
    val showUpdateDialog = remember { mutableStateOf(false) }
    val context = LocalContext.current

    ExternalNavigation(activity, navigator)

    LaunchedEffect(Unit) {
        if (prefs.getBoolean("auto_update_check", true)) {
            withContext(Dispatchers.IO) {
                 // Delay a bit to wait for network connection
                 kotlinx.coroutines.delay(2000)
                 val hasUpdate = me.bmax.apatch.util.UpdateChecker.checkUpdate()
                 if (hasUpdate) {
                     showUpdateDialog.value = true
                 }
            }
        }
    }

    if (showUpdateDialog.value) {
        UpdateDialog(
            onDismiss = { showUpdateDialog.value = false },
            onUpdate = {
                showUpdateDialog.value = false
                UpdateChecker.openUpdateUrl(context)
            }
        )
    }

    // 读取导航栏模式设置
    var navMode by remember { mutableStateOf(prefs.getString("nav_mode", "floating") ?: "floating") }
    var floatingAutoHide by remember { mutableStateOf(prefs.getBoolean("floating_auto_hide", true)) }
    var floatingSwipeHide by remember { mutableStateOf(prefs.getBoolean("floating_swipe_hide", true)) }
    
    DisposableEffect(Unit) {
        val navModeListener = SharedPreferences.OnSharedPreferenceChangeListener { sharedPrefs, key ->
            when (key) {
                "nav_mode" -> navMode = sharedPrefs.getString("nav_mode", "floating") ?: "floating"
                "floating_auto_hide" -> floatingAutoHide = sharedPrefs.getBoolean("floating_auto_hide", true)
                "floating_swipe_hide" -> floatingSwipeHide = sharedPrefs.getBoolean("floating_swipe_hide", true)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(navModeListener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(navModeListener)
        }
    }

    // Scroll state for bottom bar visibility
    val isScrollingDown = remember { mutableStateOf(false) }
    val scrollOffset = remember { mutableStateOf(0f) }
    val previousScrollOffset = remember { mutableStateOf(0f) }

    // Floating bottom bar visibility & 3s auto-hide timer
    var isBottomBarVisible by rememberSaveable { mutableStateOf(true) }
    var autoHideKey by remember { mutableStateOf(0) }

    fun resetBottomBarAutoHide() {
        isBottomBarVisible = true
        autoHideKey++
    }

    // Reset bar visibility together with scroll state so the bar
    // shows immediately regardless of the previous scroll direction
    fun resetBottomBarFully() {
        resetBottomBarAutoHide()
        isScrollingDown.value = false
        scrollOffset.value = 0f
        previousScrollOffset.value = 0f
    }

    // Remember the last valid navbar selection (persists across navbar hide/show)
    val lastValidNavbarSelection = remember { mutableStateOf(0) }

    val currentRoute = navigator.current

    // Show bottom bar logic: hide when scrolling down in floating mode,
    // plus 3s auto-hide after last interaction.
    val isFloatingMode = navMode == "floating"

    // Force the floating bar back to a fully visible state whenever
    // the app returns to the foreground
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (isFloatingMode && (floatingAutoHide || floatingSwipeHide)) {
            resetBottomBarFully()
        }
    }

    LaunchedEffect(isFloatingMode, autoHideKey, floatingAutoHide) {
        if (isFloatingMode && floatingAutoHide && isBottomBarVisible) {
            delay(3000L)
            isBottomBarVisible = false
        }
    }

    // Auto-hide floating bar on secondary/detail pages (non-main-tab routes)
    val isOnMainTabPage = currentRoute in mainTabs

    val showBottomBar = if (isFloatingMode) {
        if (!isOnMainTabPage) false
        else if (!floatingAutoHide && !floatingSwipeHide) true
        else if (!floatingAutoHide) !isScrollingDown.value
        else if (!floatingSwipeHide) isBottomBarVisible
        else isBottomBarVisible && !isScrollingDown.value
    } else {
        // Docked bar mirrors the floating one: it lives on the top-level tab
        // routes only, so secondary/detail pages get the full height.
        isOnMainTabPage
    }

    // Returning from a secondary page to a main tab: show the bar
    // immediately with scroll state reset
    val previousRoute = remember { mutableStateOf<Route?>(null) }
    LaunchedEffect(currentRoute, isFloatingMode) {
        if (isFloatingMode) {
            val isCurrentTab = currentRoute in mainTabs
            val wasPreviousTab = previousRoute.value in mainTabs
            if (isCurrentTab && !wasPreviousTab && previousRoute.value != null) {
                resetBottomBarFully()
            }
            previousRoute.value = currentRoute
        }
    }

    // 使用 BoxWithConstraints 检测屏幕宽度
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = useNavigationRail(navMode, maxWidth, maxHeight)
        val availability = LocalSettingsAvailability.current
        val showApm by rememberBoolPref("show_nav_apm", true)
        val showKpm by rememberBoolPref("show_nav_kpm", true)
        val showSuperUser by rememberBoolPref("show_nav_superuser", true)
        // One destination list for the bar, the rail and the pager, so a hidden
        // tab cannot stay reachable by swiping or leave the indicator behind.
        val visibleDestinations = visibleBottomDestinations(
            availability = availability,
            showApm = showApm,
            showKpm = showKpm,
            showSuperUser = showSuperUser,
        )
        val pagerTabs = visibleDestinations.map { it.direction }
        val availabilityKnown = availability.kernel != APApplication.State.UNKNOWN_STATE &&
            availability.android != APApplication.State.UNKNOWN_STATE
        LaunchedEffect(visibleDestinations, availabilityKnown) {
            if (availabilityKnown && visibleDestinations.none { it.direction == navigator.tab }) {
                navigator.selectTab(visibleDestinations.first().direction)
            }
        }

        val bottomBarVisibleState = remember { mutableStateOf(showBottomBar) }
        bottomBarVisibleState.value = showBottomBar
        val shouldExposeContentToLiquid = true
        val floatingLiquidState = if (
            isFloatingMode &&
            showBottomBar &&
            isOnMainTabPage &&
            BackgroundConfig.isNavBarGlassEnabled &&
            isRealTimeBlurAvailable()
        ) {
            rememberNavBarGlassLiquidState()
        } else null

        val wallpaperActive = LocalFolkWallpaperTokens.current != null
        val scrollConnection = rememberScrollConnection(
            isScrollingDown, scrollOffset, previousScrollOffset,
            onUserScroll = { resetBottomBarAutoHide() }
        )

        Box(modifier = Modifier.fillMaxSize().trackNavPointer(navOriginState)) {
            val baseContentModifier = Modifier
                .navBarLiquefiable(
                    if (shouldExposeContentToLiquid) floatingLiquidState else null
                )
                .then(
                    when {
                        isFloatingMode -> Modifier.nestedScroll(scrollConnection)
                        !useNavigationRail -> Modifier.padding(bottom = if (showBottomBar) 80.dp else 0.dp)
                        else -> Modifier
                    }
                )

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavigationRail) NavigationRailBar(navigator, visibleDestinations)
                CompositionLocalProvider(
                    LocalSnackbarHost provides snackBarHostState,
                    LocalScrollState provides if (isFloatingMode) ScrollState(
                        isScrollingDown = isScrollingDown,
                        scrollOffset = scrollOffset,
                        previousScrollOffset = previousScrollOffset
                    ) else null,
                    LocalBottomBarVisible provides bottomBarVisibleState,
                    LocalIsFloatingNavMode provides isFloatingMode
                ) {
                    AppNavDisplay(
                        navigator = navigator,
                        modifier = Modifier.weight(1f).then(baseContentModifier),
                        useRail = useNavigationRail,
                        wallpaperActive = wallpaperActive,
                        origins = navOriginState,
                        backToHome = true,
                        pagerTabs = pagerTabs,
                        onBack = {
                            if (isFloatingMode && navigator.current in mainTabs) resetBottomBarFully()
                            navigator.popBackStack()
                        },
                    )
                }
            }

            if (!useNavigationRail) {
                if (isFloatingMode) {
                    AnimatedVisibility(
                        visible = showBottomBar,
                        modifier = Modifier.align(Alignment.BottomCenter),
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                    ) {
                        BottomBar(
                            navigator = navigator,
                            visibleDestinations = visibleDestinations,
                            isFloating = true,
                            lastValidSelection = lastValidNavbarSelection,
                            onUserInteraction = { resetBottomBarAutoHide() },
                            liquidState = floatingLiquidState
                        )
                    }
                } else {
                    AnimatedVisibility(
                        visible = showBottomBar,
                        modifier = Modifier.align(Alignment.BottomCenter),
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                    ) {
                        BottomBar(
                            navigator = navigator,
                            visibleDestinations = visibleDestinations,
                            isFloating = false,
                            lastValidSelection = lastValidNavbarSelection
                        )
                    }
                }
            }

            if (BuildConfig.DEBUG) {
                DebugBuildRibbon(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .offset(x = 30.dp, y = -22.dp)
                )
            }
        }
    }
    }
    AuthenticationHost(authenticationSession)
    }
}
}
