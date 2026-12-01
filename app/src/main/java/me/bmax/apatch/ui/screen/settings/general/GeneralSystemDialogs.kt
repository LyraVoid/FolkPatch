@file:OptIn(ExperimentalMaterial3Api::class)
package me.bmax.apatch.ui.screen.settings.general

import me.bmax.apatch.ui.theme.tokens.FolkDimens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.folk.ExpressiveDialog
import me.bmax.apatch.ui.component.SegmentedSelectableItem
import me.bmax.apatch.util.*
import me.bmax.apatch.ui.theme.tokens.FolkShape


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SELinuxModeDialog(
    showDialog: MutableState<Boolean>,
    currentMode: String,
    onModeChanged: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedMode by remember { mutableStateOf(currentMode) }
    var showConfirmationDialog by remember { mutableStateOf(false) }

    ExpressiveDialog(
        onDismissRequest = { showDialog.value = false },
    ) {
        Column(modifier = Modifier.padding(FolkDimens.Size24)) {
            Text(
                text = stringResource(R.string.settings_selinux_mode),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = FolkDimens.Size16)
            )

            Surface(
                shape = FolkShape.Corner12,
                color = AlertDialogDefaults.containerColor,
                tonalElevation = FolkDimens.Size2
            ) {
                Column {
                    SegmentedSelectableItem(
                        title = stringResource(R.string.settings_selinux_mode_enforcing),
                        summary = stringResource(R.string.settings_selinux_mode_enforcing_summary),
                        selected = selectedMode == "Enforcing",
                        onClick = { selectedMode = "Enforcing" }
                    )

                    SegmentedSelectableItem(
                        title = stringResource(R.string.settings_selinux_mode_permissive),
                        summary = stringResource(R.string.settings_selinux_mode_permissive_summary),
                        selected = selectedMode == "Permissive",
                        onClick = { selectedMode = "Permissive" }
                    )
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

                Button(
                    onClick = {
                        showConfirmationDialog = true
                    },
                    enabled = selectedMode != currentMode,
                    colors = ButtonDefaults.buttonColors(),
                ) {
                    Text(stringResource(id = android.R.string.ok))
                }
            }
        }
    }

    if (showConfirmationDialog) {
        val isPermissive = selectedMode == "Permissive"
        AlertDialog(
            onDismissRequest = { showConfirmationDialog = false },
            title = { Text(stringResource(id = R.string.settings_selinux_mode)) },
            text = {
                if (isPermissive) {
                    Text(stringResource(id = R.string.msg_selinux_permissive_warning))
                } else {
                    Text(stringResource(id = R.string.msg_selinux_enforcing_confirm))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val success = setSELinuxMode(selectedMode == "Enforcing")
                        if (success) {
                            onModeChanged(selectedMode)
                        }
                        showDialog.value = false
                        showConfirmationDialog = false
                    }
                ) {
                    Text(stringResource(id = android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmationDialog = false }
                ) {
                    Text(stringResource(id = android.R.string.cancel))
                }
            }
        )
    }
}
