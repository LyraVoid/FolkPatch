package me.bmax.apatch.ui.screen.settings.appearance

import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import kotlinx.coroutines.launch
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.LoadingDialogHandle
import me.bmax.apatch.ui.component.SegmentedChoiceMenu
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedColumnScope
import me.bmax.apatch.ui.component.SegmentedNavigationItem
import me.bmax.apatch.ui.theme.tokens.FolkDimens
import me.bmax.apatch.ui.component.folk.folkGroupColor
import me.bmax.apatch.ui.component.folk.navOrigin
import me.bmax.apatch.ui.component.rememberConfirmDialog
import me.bmax.apatch.ui.theme.ThemeManager

@Composable
fun ThemePackageSection(
    flat: Boolean,
    highlightKey: String?,
    showExportDialog: MutableState<Boolean>,
    showFilePicker: MutableState<Boolean>,
    snackBarHost: SnackbarHostState,
    loadingDialog: LoadingDialogHandle,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    SegmentedColumn(
        modifier = Modifier.padding(top = FolkDimens.Size12),
        title = stringResource(R.string.settings_theme_package),
        flat = flat,
        highlightKey = highlightKey,
    ) {
        item(key = "appearance_save_theme") {
            SegmentedNavigationItem(
                icon = Icons.Filled.FileDownload,
                title = stringResource(R.string.settings_save_theme),
                summary = stringResource(R.string.settings_save_theme_summary),
                onClick = { showExportDialog.value = true },
            )
        }

        item(key = "appearance_import_theme") {
            SegmentedNavigationItem(
                icon = Icons.Filled.FileUpload,
                title = stringResource(R.string.settings_import_theme),
                summary = stringResource(R.string.settings_import_theme_summary),
                onClick = { showFilePicker.value = true },
            )
        }

        item(key = "appearance_reset_theme") {
            val resetThemeDialog = rememberConfirmDialog(
                onConfirm = {
                    scope.launch {
                        loadingDialog.show()
                        val success = ThemeManager.resetTheme(context)
                        loadingDialog.hide()
                        snackBarHost.showSnackbar(
                            message = if (success) context.getString(R.string.settings_theme_reset) else context.getString(R.string.settings_theme_reset_failed),
                        )
                    }
                },
            )
            val title = stringResource(R.string.settings_reset_theme)
            val confirmation = stringResource(R.string.settings_reset_theme_confirm)
            SegmentedNavigationItem(
                icon = Icons.Filled.RestartAlt,
                title = title,
                summary = stringResource(R.string.settings_reset_theme_summary),
                onClick = { resetThemeDialog.showConfirm(title = title, content = confirmation) },
            )
        }
    }
}

internal fun SegmentedColumnScope.themeStoreItems(
    onNavigateToThemeStore: () -> Unit,
    themeStoreMode: String?,
    onThemeStoreModeChanged: ((String) -> Unit)?,
    snackBarHost: SnackbarHostState,
) {
    item(key = "appearance_theme_store") {
        SegmentedNavigationItem(
            icon = Icons.Filled.ShoppingBag,
            title = stringResource(R.string.theme_store_title),
            summary = stringResource(if (themeStoreMode == "compat") R.string.theme_mode_compat_desc else R.string.theme_store_subtitle),
            modifier = Modifier.navOrigin(color = folkGroupColor()),
            onClick = onNavigateToThemeStore,
        )
    }

    item(key = "appearance_theme_store_mode") {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        SegmentedChoiceMenu(
            icon = Icons.Filled.Language,
            title = stringResource(R.string.settings_theme_store_mode_title),
            summary = stringResource(R.string.settings_theme_mode_summary),
            choices = listOf(
                "builtin" to stringResource(R.string.theme_mode_builtin),
                "compat" to stringResource(R.string.theme_mode_compat),
            ),
            selected = themeStoreMode,
            onSelect = { mode ->
                APApplication.sharedPreferences.edit { putString("theme_mode", mode) }
                onThemeStoreModeChanged?.invoke(mode)
                val label = if (mode == "compat") R.string.theme_mode_compat_label else R.string.theme_mode_builtin_label
                scope.launch { snackBarHost.showSnackbar(context.getString(R.string.theme_mode_switched, context.getString(label))) }
            },
        )
    }
}
