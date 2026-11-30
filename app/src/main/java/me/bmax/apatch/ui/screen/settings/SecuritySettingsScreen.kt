package me.bmax.apatch.ui.screen.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.folk.FolkSettingsScaffold
import me.bmax.apatch.ui.theme.BackgroundConfig
import me.bmax.apatch.util.ui.LocalSnackbarHost

@Destination<RootGraph>(wrappers = [me.bmax.apatch.ui.navigation.NavContainerTransformWrapper::class])
@Composable
fun SecuritySettingsScreen(
    navigator: DestinationsNavigator,
    highlightKey: String? = null,
    authentication: Boolean = false,
) {
    val kPatchReady = LocalSettingsAvailability.current.kernelReady

    val snackBarHost = LocalSnackbarHost.current
    val flat = BackgroundConfig.isCustomBackgroundEnabled || BackgroundConfig.settingsBackgroundUri != null

    FolkSettingsScaffold(
        title = stringResource(if (authentication) R.string.settings_section_security_auth else R.string.settings_category_security),
        onBack = { navigator.popBackStack() },
        snackbarHostState = snackBarHost,
    ) {
        item(key = "security_content") {
            SecuritySettingsContent(
                snackBarHost = snackBarHost,
                kPatchReady = kPatchReady,
                authentication = authentication,
                flat = flat,
                highlightKey = highlightKey,
            )
        }
    }
}
