package me.bmax.apatch.ui.screen.settings

import androidx.compose.runtime.Composable
import me.bmax.apatch.ui.navigation.Navigator

@Composable
fun ModuleSettingsScreen(navigator: Navigator, highlightKey: String? = null) {
    BehaviorSettingsScreen(navigator, highlightKey ?: "module_more_info")
}
