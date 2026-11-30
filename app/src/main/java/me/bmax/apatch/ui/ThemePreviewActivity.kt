package me.bmax.apatch.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import com.ramcosta.composedestinations.generated.NavGraphs
import com.ramcosta.composedestinations.navigation.EmptyDestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.folk.LocalNavOriginState
import me.bmax.apatch.ui.component.folk.TopBarBackButton
import me.bmax.apatch.ui.component.folk.rememberNavOriginState
import me.bmax.apatch.ui.navigation.BottomBar
import me.bmax.apatch.ui.navigation.BottomBarDestination
import me.bmax.apatch.ui.navigation.LocalBottomBarVisible
import me.bmax.apatch.ui.navigation.LocalIsFloatingNavMode
import me.bmax.apatch.ui.navigation.LocalPreviewBackSlot
import me.bmax.apatch.ui.navigation.NavigationRailBar
import me.bmax.apatch.ui.navigation.createNavTransitions
import me.bmax.apatch.ui.navigation.useNavigationRail
import me.bmax.apatch.ui.screen.home.HomeScreen
import me.bmax.apatch.ui.screen.module.KPModuleScreen
import me.bmax.apatch.ui.screen.module.APModuleScreen
import me.bmax.apatch.ui.screen.superuser.SuperUserScreen
import me.bmax.apatch.ui.screen.misc.SettingScreen
import me.bmax.apatch.ui.screen.settings.LocalSettingsAvailability
import me.bmax.apatch.ui.screen.settings.rememberSettingsAvailability
import me.bmax.apatch.util.ui.LocalSnackbarHost
import me.bmax.apatch.util.ui.isRealTimeBlurAvailable
import me.bmax.apatch.util.ui.navBarLiquefiable
import me.bmax.apatch.util.ui.rememberNavBarGlassLiquidState
import me.bmax.apatch.ui.theme.tokens.LocalFolkWallpaperTokens
import me.bmax.apatch.ui.theme.APatchThemeWithBackground
import me.bmax.apatch.ui.theme.BackgroundConfig
import me.bmax.apatch.ui.theme.DisplaySettings
import me.bmax.apatch.ui.theme.LocalThemePreviewBack
import me.bmax.apatch.ui.theme.PreparedTheme
import me.bmax.apatch.ui.theme.ThemeImportService
import me.bmax.apatch.ui.theme.ThemePart
import me.bmax.apatch.ui.theme.ThemePreviewSnapshot
import me.bmax.apatch.ui.theme.ThemeSelection
import me.bmax.apatch.ui.theme.ThemeValidation
import me.bmax.apatch.ui.theme.themePreviewSnapshot
import kotlin.math.roundToInt
import org.json.JSONObject

class ThemePreviewActivity : ComponentActivity() {
    companion object {
        private const val EXTRA_DIRECTORY = "theme_preview_directory"
        private const val EXTRA_URI = "theme_preview_uri"
        private const val EXTRA_PARTS = "theme_preview_parts"

        fun start(context: Context, directory: File, selection: ThemeSelection) {
            context.startActivity(
                Intent(context, ThemePreviewActivity::class.java)
                    .putExtra(EXTRA_DIRECTORY, directory.absolutePath)
                    .putStringArrayListExtra(
                        EXTRA_PARTS,
                        ArrayList(selection.parts.map(ThemePart::name)),
                    ),
            )
        }

        fun start(
            context: Context,
            source: Uri,
            selection: ThemeSelection = ThemeSelection.All,
        ) {
            context.startActivity(
                Intent(context, ThemePreviewActivity::class.java)
                    .putExtra(EXTRA_URI, source.toString())
                    .putStringArrayListExtra(
                        EXTRA_PARTS,
                        ArrayList(selection.parts.map(ThemePart::name)),
                    ),
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val directory = intent.getStringExtra(EXTRA_DIRECTORY)?.let(::File)
        val source = intent.getStringExtra(EXTRA_URI)?.let(Uri::parse)
        val parts = intent.getStringArrayListExtra(EXTRA_PARTS)
            ?.mapNotNull { runCatching { ThemePart.valueOf(it) }.getOrNull() }
            ?.toSet()
            ?: ThemePart.entries.toSet()
        setContent {
            val systemDark = isSystemInDarkTheme()
            var prepared by remember { mutableStateOf<PreparedTheme?>(null) }
            var input by remember { mutableStateOf<Result<PreviewInput>?>(null) }
            var loaded by remember { mutableStateOf<Result<ThemePreviewSnapshot>?>(null) }
            DisposableEffect(Unit) {
                onDispose {
                    prepared?.close()
                }
            }
            LaunchedEffect(directory, source) {
                input = when {
                    directory != null -> withContext(Dispatchers.IO) {
                        runCatching {
                            val json = JSONObject(File(directory, "original.json").readText())
                            val files = directory.listFiles().orEmpty()
                                .filter { it.isFile && it.name !in setOf("original.json", "theme.json") }
                                .associateBy(File::getName)
                            ThemeValidation.validate(json, files)
                            PreviewInput(json, files, parts)
                        }
                    }
                    source != null -> ThemeImportService.preparePreview(
                        this@ThemePreviewActivity,
                        source,
                    ).map { theme ->
                        prepared = theme
                        PreviewInput(theme.json, theme.files, parts intersect theme.available)
                    }

                    else -> Result.failure(IllegalArgumentException("Missing theme source"))
                }
            }
            LaunchedEffect(input, systemDark) {
                loaded = withContext(Dispatchers.IO) {
                    input?.mapCatching { (json, files, selectedParts) ->
                        themePreviewSnapshot(this@ThemePreviewActivity, json, files, ThemeSelection(selectedParts), systemDark)
                    }
                }
            }
            val result = loaded
            if (result == null) {
                MaterialTheme {
                    Surface(Modifier.fillMaxSize()) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
            } else if (result.isFailure) {
                MaterialTheme {
                    Surface(Modifier.fillMaxSize()) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(androidx.compose.ui.res.stringResource(R.string.theme_preview_unavailable))
                        }
                    }
                }
            } else {
                ThemePreviewContent(result.getOrThrow(), onBack = ::finish)
            }
        }
    }
}

private data class PreviewInput(val json: JSONObject, val files: Map<String, File>, val parts: Set<ThemePart>)

@Composable
private fun ThemePreviewContent(snapshot: ThemePreviewSnapshot, onBack: () -> Unit) {
    val prefs = APApplication.sharedPreferences
    val systemDensity = LocalDensity.current
    val density = remember(systemDensity) {
        Density(systemDensity.density * DisplaySettings.pageScale, systemDensity.fontScale)
    }
    val navMode = prefs.getString("nav_mode", "floating") ?: "floating"
    val floating = navMode == "floating"
    val navController = rememberNavController()
    val navOriginState = rememberNavOriginState()
    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
    val bottomBarRoutes = remember {
        BottomBarDestination.entries.map { it.direction.route }.toSet()
    }
    val availability = rememberSettingsAvailability(checkRoot = false)

    CompositionLocalProvider(
        LocalDensity provides density,
        LocalLayoutVariant provides LayoutVariant.fromValue(
            prefs.getString("layout_variant", LayoutVariant.M3E),
        ),
        LocalSettingsAvailability provides availability,
        LocalSnackbarHost provides snackbarHostState,
        LocalThemePreviewBack provides onBack,
        LocalBottomBarVisible provides remember { mutableStateOf(true) },
        LocalIsFloatingNavMode provides floating,
        LocalNavOriginState provides navOriginState,
    ) {
        APatchThemeWithBackground(navController, snapshot) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val useRail = useNavigationRail(navMode, maxWidth, maxHeight)
                val wallpaperActive = LocalFolkWallpaperTokens.current != null
                val transitions = remember(bottomBarRoutes, useRail, navOriginState, wallpaperActive) {
                    createNavTransitions(bottomBarRoutes, useRail, navOriginState, wallpaperActive)
                }
                val route by navController.currentBackStackEntryAsState()
                val liquidState = if (floating && BackgroundConfig.isNavBarGlassEnabled && isRealTimeBlurAvailable()) {
                    rememberNavBarGlassLiquidState()
                } else null
                val content: @Composable (Modifier) -> Unit = { modifier ->
                    NavHost(
                        navController = navController,
                        startDestination = BottomBarDestination.Home.direction.route,
                        route = NavGraphs.root.route,
                        modifier = modifier.navBarLiquefiable(liquidState.takeUnless {
                            route?.destination?.route == BottomBarDestination.Settings.direction.route
                        }),
                        contentAlignment = Alignment.TopCenter,
                        enterTransition = transitions.enterTransition,
                        exitTransition = transitions.exitTransition,
                        popEnterTransition = transitions.popEnterTransition,
                        popExitTransition = transitions.popExitTransition,
                    ) {
                        BottomBarDestination.entries.forEach { page ->
                            composable(page.direction.route) {
                                ReadOnlyPreviewPage(page, stringResource(page.label)) {
                                    val navigator = EmptyDestinationsNavigator
                                    when (page) {
                                        BottomBarDestination.Home -> HomeScreen(navigator)
                                        BottomBarDestination.KModule -> KPModuleScreen(navigator)
                                        BottomBarDestination.SuperUser -> SuperUserScreen(navigator)
                                        BottomBarDestination.AModule -> APModuleScreen(navigator)
                                        BottomBarDestination.Settings -> SettingScreen(navigator)
                                    }
                                }
                            }
                        }
                    }
                }
                if (useRail) {
                    Row(Modifier.fillMaxSize()) {
                        NavigationRailBar(navController)
                        content(Modifier.weight(1f))
                    }
                } else {
                    content(Modifier.fillMaxSize().padding(bottom = if (floating) 0.dp else 80.dp))
                    BottomBar(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        navController = navController,
                        isFloating = floating,
                        liquidState = liquidState,
                    )
                }
                BackHandler(onBack = onBack)
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ReadOnlyPreviewPage(page: BottomBarDestination, title: String, content: @Composable () -> Unit) {
    val back = LocalThemePreviewBack.current ?: return
    var pageOrigin by remember { mutableStateOf(Offset.Zero) }
    var slotOrigin by remember { mutableStateOf<Offset?>(null) }
    val locateSlot: (LayoutCoordinates) -> Unit = remember {
        { slotOrigin = it.positionInRoot() }
    }
    Box(
        Modifier.fillMaxSize()
            .onGloballyPositioned { pageOrigin = it.positionInRoot() }
            .semantics {
                paneTitle = title
                testTagsAsResourceId = true
                testTag = "theme_preview_${page.name}"
            },
    ) {
        Box(
            Modifier.fillMaxSize()
                .clearAndSetSemantics {}
                .focusProperties { canFocus = false }
                .onPreviewKeyEvent { true },
        ) {
            CompositionLocalProvider(LocalPreviewBackSlot provides locateSlot, content = content)
        }
        Box(Modifier.fillMaxSize().pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).consume()
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        })
        val backPosition = slotOrigin?.minus(pageOrigin)
        val backModifier = if (backPosition == null) {
            Modifier.align(Alignment.TopStart).statusBarsPadding()
        } else {
            Modifier.align(AbsoluteAlignment.TopLeft).absoluteOffset {
                IntOffset(backPosition.x.roundToInt(), backPosition.y.roundToInt())
            }
        }
        Box(backModifier) {
            TopBarBackButton(
                onClick = back,
                contentDescription = stringResource(R.string.theme_preview_back),
            )
        }
    }
}
