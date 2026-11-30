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
import me.bmax.apatch.ui.component.folk.ExpressiveDialog
import me.bmax.apatch.ui.component.SegmentedSelectableItem
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.util.*
import me.bmax.apatch.ui.theme.tokens.ContinuousCornerShape
import me.bmax.apatch.ui.theme.tokens.FolkShape

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomAppTitleDialog(showDialog: MutableState<Boolean>, snackBarHost: SnackbarHostState, onTitleChanged: (String) -> Unit = {}) {
    val prefs = APApplication.sharedPreferences
    var customTitle by remember {
        mutableStateOf(prefs.getString("custom_app_title", "FolkPatch") ?: "FolkPatch")
    }

    ExpressiveDialog(
        onDismissRequest = { showDialog.value = false },
    ) {
        Column(
            modifier = Modifier.padding(FolkDimens.Size16),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(FolkDimens.Size16)
        ) {
            Text(
                text = stringResource(R.string.custom_app_title_dialog_title),
                style = MaterialTheme.typography.titleMedium
            )
            OutlinedTextField(
                value = customTitle,
                onValueChange = { customTitle = it },
                placeholder = { Text(stringResource(R.string.custom_app_title_dialog_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { showDialog.value = false }) {
                    Text(stringResource(R.string.cancel))
                }
                TextButton(onClick = {
                    val trimmed = customTitle.trim()
                    if (trimmed.isEmpty()) {
                        showDialog.value = false
                        return@TextButton
                    }
                    prefs.edit { putString("custom_app_title", trimmed) }
                    onTitleChanged(trimmed)
                    showDialog.value = false
                }) {
                    Text(stringResource(R.string.custom_app_title_dialog_confirm))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppListLoadingSchemeDialog(showDialog: MutableState<Boolean>, onSchemeChanged: (String) -> Unit = {}) {
    val prefs = APApplication.sharedPreferences

    ExpressiveDialog(
        onDismissRequest = { showDialog.value = false },
    ) {
        Column(modifier = Modifier.padding(FolkDimens.Size24)) {
            Text(
                text = stringResource(R.string.settings_app_list_loading_scheme),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = FolkDimens.Size16)
            )

            val currentScheme = remember { prefs.getString("app_list_loading_scheme", "root_service") }

            Surface(
                shape = FolkShape.Corner12,
                color = AlertDialogDefaults.containerColor,
                tonalElevation = FolkDimens.Size2
            ) {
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
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = FolkDimens.Size24),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { showDialog.value = false }) {
                    Text(stringResource(id = android.R.string.cancel))
                }
            }
        }
    }
}
