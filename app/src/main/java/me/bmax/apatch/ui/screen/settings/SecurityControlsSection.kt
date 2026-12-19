package me.bmax.apatch.ui.screen.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Security
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedNavigationItem
import me.bmax.apatch.ui.component.SegmentedSwitchItem
import me.bmax.apatch.ui.component.SegmentedValueItem
import me.bmax.apatch.ui.screen.settings.general.ResetSUPathDialog
import me.bmax.apatch.ui.screen.settings.general.SELinuxModeDialog
import me.bmax.apatch.util.getKernelVersionCode
import me.bmax.apatch.util.getSELinuxMode
import me.bmax.apatch.util.isGkiKernel
import me.bmax.apatch.util.rootShellForResult

/** SELinux and su-path controls: the kernel-side security switches. */
@Composable
fun SecurityControlsSection(
    highlightKey: String? = null,
) {
    val prefs = APApplication.sharedPreferences
    val scope = rememberCoroutineScope()
    val availability = LocalSettingsAvailability.current
    val kPatchReady = availability.kernelReady
    val aPatchReady = availability.functionsReady

    SegmentedColumn(highlightKey = highlightKey) {
        item(key = "general_selinux_hide", visible = kPatchReady) {
            val kernelVersion = remember { getKernelVersionCode() }
            val kernelSupported = (kernelVersion ?: 0) >= 419
            val isGki = remember { isGkiKernel() }
            var selinuxHideEnabled by rememberSaveable {
                mutableStateOf(prefs.getBoolean("selinux_hide_enabled", false))
            }
            val showWarning = remember { mutableStateOf(false) }

            fun apply(enabled: Boolean) {
                scope.launch(Dispatchers.IO) {
                    val mode = if (enabled) "selinux_hide" else "magiskpolicy"
                    val config = APApplication.AP_CONFIG_FILE
                    val marker = APApplication.SELINUX_HIDE_FILE
                    val command = "mkdir -p ${APApplication.APATCH_FOLDER} && touch $config && " +
                        "(grep -v '^[[:space:]]*selinux_mode[[:space:]]*=' $config > $config.tmp || true) && " +
                        "echo selinux_mode=$mode >> $config.tmp && mv $config.tmp $config && " +
                        (if (enabled) "touch $marker" else "rm -f $marker")
                    val result = rootShellForResult(command)
                    if (result.isSuccess) {
                        selinuxHideEnabled = enabled
                        prefs.edit().putBoolean("selinux_hide_enabled", enabled).apply()
                    }
                }
            }

            SegmentedSwitchItem(
                icon = Icons.Outlined.Security,
                title = stringResource(id = R.string.settings_selinux_hide),
                summary = stringResource(id = R.string.settings_selinux_hide_summary),
                checked = selinuxHideEnabled,
                enabled = kernelSupported,
                onCheckedChange = { enabled ->
                    if (!enabled) {
                        apply(false)
                    } else if ((kernelVersion ?: 0) < 510 || !isGki) {
                        showWarning.value = true
                    } else {
                        apply(true)
                    }
                },
            )

            if (showWarning.value) {
                SelinuxHideWarningDialog(
                    showDialog = showWarning,
                    kernelVersion = kernelVersion,
                    isGki = isGki,
                    onConfirm = { apply(true) },
                )
            }
        }

        item(key = "general_selinux_mode", visible = kPatchReady && aPatchReady) {
            var currentMode by rememberSaveable { mutableStateOf("Unknown") }
            val showDialog = remember { mutableStateOf(false) }
            LaunchedEffect(kPatchReady, aPatchReady) {
                if (kPatchReady && aPatchReady) {
                    withContext(Dispatchers.IO) { currentMode = getSELinuxMode() }
                }
            }
            val modeLabel = when (currentMode) {
                "Enforcing" -> stringResource(R.string.settings_selinux_mode_enforcing)
                "Permissive" -> stringResource(R.string.settings_selinux_mode_permissive)
                else -> stringResource(R.string.home_selinux_status_unknown)
            }
            SegmentedValueItem(
                icon = Icons.Outlined.Security,
                title = stringResource(R.string.settings_selinux_mode),
                summary = stringResource(R.string.settings_selinux_current_mode, modeLabel),
                onClick = { showDialog.value = true },
            )
            if (showDialog.value) {
                SELinuxModeDialog(
                    showDialog = showDialog,
                    currentMode = currentMode,
                    onModeChanged = { mode -> currentMode = mode },
                )
            }
        }

        item(key = "general_reset_su_path", visible = aPatchReady) {
            val showDialog = remember { mutableStateOf(false) }
            SegmentedNavigationItem(
                icon = Icons.Outlined.LinkOff,
                title = stringResource(R.string.setting_reset_su_path),
                onClick = { showDialog.value = true },
            )
            if (showDialog.value) {
                ResetSUPathDialog(showDialog)
            }
        }
    }
}
