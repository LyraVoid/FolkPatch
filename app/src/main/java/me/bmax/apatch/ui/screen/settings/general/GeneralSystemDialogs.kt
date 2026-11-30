@file:OptIn(ExperimentalMaterial3Api::class)
package me.bmax.apatch.ui.screen.settings.general

import me.bmax.apatch.ui.theme.tokens.FolkDimens

import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.Natives
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.folk.ExpressiveDialog
import me.bmax.apatch.ui.component.SegmentedSelectableItem
import me.bmax.apatch.util.*
import me.bmax.apatch.util.ui.showToast
import me.bmax.apatch.ui.theme.tokens.ContinuousCornerShape
import me.bmax.apatch.ui.theme.tokens.FolkShape


@Composable
fun NewAppProfileModeDialog(
    showDialog: MutableState<Boolean>,
    initialMode: Int,
    onModeChanged: (Int) -> Unit,
) {
    val context = LocalContext.current
    val currentMode = remember(initialMode) { mutableIntStateOf(initialMode) }
    val options = listOf(
        0 to R.string.settings_new_app_profile_normal,
        1 to R.string.settings_new_app_profile_root,
        2 to R.string.settings_new_app_profile_exclude,
    )

    ExpressiveDialog(
        onDismissRequest = { showDialog.value = false },
    ) {
        Column(modifier = Modifier.padding(FolkDimens.Size24)) {
            Text(
                text = stringResource(R.string.settings_new_app_profile_mode),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = FolkDimens.Size16)
            )

            Surface(
                shape = FolkShape.Corner12,
                color = AlertDialogDefaults.containerColor,
                tonalElevation = FolkDimens.Size2
            ) {
                Column {
                    options.forEach { (mode, labelId) ->
                        SegmentedSelectableItem(
                            title = stringResource(labelId),
                            selected = currentMode.intValue == mode,
                            onClick = {
                                val result = Natives.setNewAppProfileMode(mode)
                                if (result == 0L) {
                                    currentMode.intValue = mode
                                    onModeChanged(mode)
                                    showDialog.value = false
                                } else {
                                    showToast(context, context.getString(R.string.settings_new_app_profile_update_failed, result.toString()))
                                }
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

internal suspend fun loadNewAppProfileMode(prefs: SharedPreferences): Int = withContext(Dispatchers.IO) {
    val prefsValue = runCatching {
        prefs.getInt(APApplication.PREF_AUTO_EXCLUDE_NEW_APPS, 0)
    }.getOrDefault(0)
    val nativeMode = runCatching {
        Natives.getNewAppProfileMode()
    }.getOrDefault(prefsValue)
    when {
        // Native has an explicit non-zero value — trust it as authoritative
        nativeMode != 0 -> {
            if (nativeMode != prefsValue) {
                prefs.edit { putInt(APApplication.PREF_AUTO_EXCLUDE_NEW_APPS, nativeMode) }
            }
            nativeMode
        }
        // Native returned 0 (default or read failure), but prefs has a saved preference — restore native
        prefsValue != 0 -> {
            runCatching { Natives.setNewAppProfileMode(prefsValue) }
            prefsValue
        }
        // Both are 0 — true default
        else -> 0
    }
}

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
