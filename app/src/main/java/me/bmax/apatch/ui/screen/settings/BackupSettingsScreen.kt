package me.bmax.apatch.ui.screen.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.folk.FolkSettingsScaffold
import me.bmax.apatch.ui.navigation.Navigator
import me.bmax.apatch.ui.navigation.Route
import me.bmax.apatch.ui.theme.BackgroundConfig
import me.bmax.apatch.util.ui.LocalSnackbarHost

@Composable
fun BackupSettingsScreen(
    navigator: Navigator,
    onOpenBackupList: () -> Unit,
    highlightKey: String? = null,
) {
    val snackBarHost = LocalSnackbarHost.current
    val flat = BackgroundConfig.isCustomBackgroundEnabled || BackgroundConfig.settingsBackgroundUri != null

    FolkSettingsScaffold(
        title = stringResource(R.string.settings_category_backup),
        onBack = { navigator.popBackStack() },
        snackbarHostState = snackBarHost,
    ) {
        item(key = "backup_content") {
            BackupSettingsContent(
                onOpenList = onOpenBackupList,
                onBrowse = { navigator.navigate(Route.WebDavBrowser()) },
                flat = flat,
                highlightKey = highlightKey,
            )
        }
    }
}
