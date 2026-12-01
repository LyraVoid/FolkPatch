package me.bmax.apatch.ui.screen.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import me.bmax.apatch.APApplication
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.screen.settings.appearance.appearanceNavItems
import me.bmax.apatch.ui.screen.settings.appearance.appearanceNavCustomIconsItem
import me.bmax.apatch.util.rememberStringPref

@Composable
internal fun NavigationSettingsSection(kPatchReady: Boolean, flat: Boolean, highlightKey: String?, snackbar: SnackbarHostState) {
    val prefs = APApplication.sharedPreferences
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navMode by rememberStringPref("nav_mode", "floating")
    var showApm by remember { mutableStateOf(prefs.getBoolean("show_nav_apm", true)) }
    var showKpm by remember { mutableStateOf(prefs.getBoolean("show_nav_kpm", true)) }
    var showSuperUser by remember { mutableStateOf(prefs.getBoolean("show_nav_superuser", true)) }
    var autoHide by remember { mutableStateOf(prefs.getBoolean("floating_auto_hide", true)) }
    var swipeHide by remember { mutableStateOf(prefs.getBoolean("floating_swipe_hide", true)) }
    val navLayoutExpanded = remember { mutableStateOf(false) }

    SegmentedColumn(flat = flat, highlightKey = highlightKey) {
        appearanceNavItems(
            kPatchReady = kPatchReady,
            isFloatingNav = navMode == "floating",
            context = context,
            prefs = prefs,
            showNavApm = showApm,
            onShowNavApmChange = { showApm = it },
            showNavKpm = showKpm,
            onShowNavKpmChange = { showKpm = it },
            showNavSuperUser = showSuperUser,
            onShowNavSuperUserChange = { showSuperUser = it },
            navMode = navMode,
            onNavModeSelected = { mode ->
                prefs.edit { putString("nav_mode", mode) }
            },
            floatingAutoHide = autoHide,
            onFloatingAutoHideChange = { autoHide = it },
            floatingSwipeHide = swipeHide,
            onFloatingSwipeHideChange = { swipeHide = it },
            navLayoutExpanded = navLayoutExpanded,
            onNavLayoutExpandedChange = { navLayoutExpanded.value = !navLayoutExpanded.value },
        )
        appearanceNavCustomIconsItem(flat, context, prefs, scope, snackbar)
    }
}
