package me.bmax.apatch.ui.screen.settings.general

import me.bmax.apatch.ui.theme.tokens.FolkDimens
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import me.bmax.apatch.ui.component.folk.FolkDialogSurface
import me.bmax.apatch.ui.component.SegmentedSelectableItem
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.util.*
import me.bmax.apatch.ui.theme.tokens.ContinuousCornerShape
import me.bmax.apatch.ui.theme.tokens.FolkShape
import me.bmax.apatch.ui.component.folk.ExpressiveDialog
import me.bmax.apatch.ui.component.folk.FolkTextButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomAppTitleDialog(showDialog: MutableState<Boolean>, snackBarHost: SnackbarHostState, onTitleChanged: (String) -> Unit = {}) {
    val prefs = APApplication.sharedPreferences
    var customTitle by remember {
        mutableStateOf(prefs.getString("custom_app_title", "FolkPatch") ?: "FolkPatch")
    }

    ExpressiveDialog(
        onDismissRequest = { showDialog.value = false },
        title = { Text(stringResource(R.string.custom_app_title_dialog_title)) },
        text = {
            OutlinedTextField(
                value = customTitle,
                onValueChange = { customTitle = it },
                placeholder = { Text(stringResource(R.string.custom_app_title_dialog_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            FolkTextButton(onClick = {
                val trimmed = customTitle.trim()
                if (trimmed.isNotEmpty()) {
                    prefs.edit { putString("custom_app_title", trimmed) }
                    onTitleChanged(trimmed)
                }
                showDialog.value = false
            }) {
                Text(stringResource(R.string.custom_app_title_dialog_confirm))
            }
        },
        dismissButton = {
            FolkTextButton(onClick = { showDialog.value = false }) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppListLoadingSchemeDialog(showDialog: MutableState<Boolean>, onSchemeChanged: (String) -> Unit = {}) {
    val prefs = APApplication.sharedPreferences
    val currentScheme = remember { prefs.getString("app_list_loading_scheme", "root_service") }

    ExpressiveDialog(
        onDismissRequest = { showDialog.value = false },
        title = { Text(stringResource(R.string.settings_app_list_loading_scheme)) },
        text = {
            Column {
                val schemes = listOf(
                    "root_service" to R.string.app_list_loading_scheme_root_service,
                    "package_manager" to R.string.app_list_loading_scheme_package_manager
                )
                schemes.forEach { (scheme, labelId) ->
                    SegmentedSelectableItem(
                        title = stringResource(labelId),
                        selected = currentScheme == scheme,
                        onClick = {
                            prefs.edit { putString("app_list_loading_scheme", scheme) }
                            onSchemeChanged(scheme)
                            showDialog.value = false
                        }
                    )
                }
            }
        },
        confirmButton = {
            FolkTextButton(onClick = { showDialog.value = false }) {
                Text(stringResource(id = android.R.string.cancel))
            }
        },
    )
}
