package me.bmax.apatch.ui.screen.settings

import me.bmax.apatch.ui.navigation.Route
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.ui.navigation.Navigator
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.folk.FolkSettingsScaffold
import me.bmax.apatch.ui.theme.BackgroundConfig
import me.bmax.apatch.ui.component.rememberLoadingDialog
import me.bmax.apatch.ui.screen.settings.appearance.AppearanceBannerSection
import me.bmax.apatch.util.ui.LocalSnackbarHost

@Composable
fun BehaviorSettingsScreen(navigator: Navigator, highlightKey: String? = null) {
    val availability = LocalSettingsAvailability.current
    val kPatchReady = availability.kernelReady
    val aPatchReady = availability.androidReady

    val snackBarHost = LocalSnackbarHost.current
    val flat = BackgroundConfig.isCustomBackgroundEnabled || BackgroundConfig.settingsBackgroundUri != null
    val loadingDialog = rememberLoadingDialog()

    FolkSettingsScaffold(
        title = stringResource(R.string.settings_category_behavior),
        onBack = { navigator.popBackStack() },
        snackbarHostState = snackBarHost,
    ) {
        item(key = "behavior_content") {
            NavigationSettingsSection(kPatchReady, flat, highlightKey, snackBarHost)
            BehaviorSettingsContent(
                kPatchReady = kPatchReady,
                aPatchReady = aPatchReady,
                flat = flat,
                highlightKey = highlightKey,
            )
            if (kPatchReady) {
                ModuleSettingsContent(aPatchReady, flat, highlightKey)
            }
            AppearanceBannerSection(flat, highlightKey, { navigator.navigate(Route.ApiMarketplace) }, loadingDialog)
        }
    }
}
