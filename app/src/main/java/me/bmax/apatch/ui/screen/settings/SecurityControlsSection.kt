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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SegmentedChoiceMenu
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedNavigationItem
import me.bmax.apatch.ui.component.SegmentedValueItem
import me.bmax.apatch.ui.screen.settings.general.ResetSUPathDialog
import me.bmax.apatch.ui.screen.settings.general.SELinuxModeDialog
import me.bmax.apatch.util.APConfig
import me.bmax.apatch.util.getKernelVersionCode
import me.bmax.apatch.util.getSELinuxMode
import me.bmax.apatch.util.isGkiKernel

/** SELinux and su-path controls: the kernel-side security switches. */
@Composable
fun SecurityControlsSection(
    highlightKey: String? = null,
) {
    val scope = rememberCoroutineScope()
    val availability = LocalSettingsAvailability.current
    val kPatchReady = availability.kernelReady
    val aPatchReady = availability.functionsReady
    val selinuxModeLabels = listOf(
        stringResource(R.string.settings_selinux_mode_magiskpolicy),
        stringResource(R.string.settings_selinux_mode_hide),
        stringResource(R.string.settings_selinux_mode_avc),
    )

    SegmentedColumn(highlightKey = highlightKey) {
        item(key = "general_selinux_mode", visible = kPatchReady && aPatchReady) {
            var selinuxMode by remember { mutableStateOf(SelinuxMode.MAGISKPOLICY) }
            var pendingMode by remember { mutableStateOf<SelinuxMode?>(null) }
            val showWarning = remember { mutableStateOf(false) }
            val kernelVersion = remember { getKernelVersionCode() }
            val isGki = remember { isGkiKernel() }

            suspend fun refreshConfig() {
                val mode = withContext(Dispatchers.IO) {
                    SelinuxMode.fromConfigValue(APConfig.get(APConfig.KEY_SELINUX_MODE))
                }
                selinuxMode = mode
            }

            fun applyMode(mode: SelinuxMode) {
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        APConfig.set(APConfig.KEY_SELINUX_MODE, mode.configValue)
                    }
                    if (saved) {
                        selinuxMode = mode
                    } else {
                        refreshConfig()
                    }
                }
            }

            LaunchedEffect(kPatchReady, aPatchReady) {
                if (kPatchReady && aPatchReady) refreshConfig()
            }
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                if (kPatchReady && aPatchReady) scope.launch { refreshConfig() }
            }

            SegmentedChoiceMenu(
                icon = Icons.Outlined.Security,
                title = stringResource(R.string.settings_selinux_mode),
                summary = stringResource(R.string.settings_selinux_mode_summary),
                choices = SelinuxMode.entries.mapIndexed { index, mode -> mode to selinuxModeLabels[index] },
                selected = selinuxMode,
                onSelect = { mode ->
                    if (mode == selinuxMode) return@SegmentedChoiceMenu
                    if (mode == SelinuxMode.SELINUX_HIDE && ((kernelVersion ?: 0) < 510 || !isGki)) {
                        pendingMode = mode
                        showWarning.value = true
                    } else {
                        applyMode(mode)
                    }
                },
            )

            if (showWarning.value) {
                SelinuxHideWarningDialog(
                    showDialog = showWarning,
                    kernelVersion = kernelVersion,
                    isGki = isGki,
                    onConfirm = { pendingMode?.let(::applyMode) },
                )
            }
        }

        item(key = "general_selinux_runtime", visible = kPatchReady && aPatchReady) {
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
                title = stringResource(R.string.home_selinux_status),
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
