package me.bmax.apatch.ui.screen.settings

import androidx.compose.runtime.Composable
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

@Destination<RootGraph>(wrappers = [me.bmax.apatch.ui.navigation.NavContainerTransformWrapper::class])
@Composable
fun ModuleSettingsScreen(navigator: DestinationsNavigator, highlightKey: String? = null) {
    BehaviorSettingsScreen(navigator, highlightKey ?: "module_more_info")
}
