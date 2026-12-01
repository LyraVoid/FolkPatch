package me.bmax.apatch.ui.screen.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedSwitchItem
import me.bmax.apatch.ui.component.SegmentedNavigationItem
import androidx.compose.material.icons.outlined.*

@Composable
fun FunctionSettingsContent(
    kPatchReady: Boolean,
    aPatchReady: Boolean,
    jailbreakEnabled: Boolean,
    onJailbreakChange: (Boolean) -> Unit,
    jailbreakAvailable: Boolean = true,
    isHideServiceEnabled: Boolean,
    onHideServiceChange: (Boolean) -> Unit,
    isKernelSpoofEnabled: Boolean,
    onKernelSpoofChange: (Boolean) -> Unit,
    kernelSpoofVersion: String,
    onKernelSpoofVersionChange: (String) -> Unit,
    kernelSpoofBuildTime: String,
    onKernelSpoofBuildTimeChange: (String) -> Unit,
    onKernelSpoofSave: () -> Unit,
    onKernelSpoofRestore: () -> Unit,
    snackBarHost: SnackbarHostState,
    isPathHideEnabled: Boolean,
    onPathHideChange: (Boolean) -> Unit,
    pathHidePaths: String,
    onPathHidePathsChange: (String) -> Unit,
    onPathHideSave: () -> Unit,
    isPathHideUidMode: Boolean,
    onPathHideUidModeChange: (Boolean) -> Unit,
    isPathHideFilterSystem: Boolean,
    onPathHideFilterSystemChange: (Boolean) -> Unit,
    selectedUids: Set<Int>,
    onUidToggle: (Int) -> Unit,
    onUidRemoveStale: () -> Unit,
    onOpenMountCleanup: () -> Unit,
    onOpenFolkZygiskPanel: () -> Unit,
    isNetIsolateEnabled: Boolean,
    onNetIsolateChange: (Boolean) -> Unit,
    niSelectedUids: Set<Int>,
    onNiUidToggle: (Int) -> Unit,
    flat: Boolean = false,
    highlightKey: String? = null,
) {
    val hideServiceTitle = stringResource(id = R.string.settings_hide_service)
    val hideServiceSummary = stringResource(id = R.string.settings_hide_service_summary)
    val umountServiceSummary = stringResource(id = R.string.settings_umount_service_summary)

    if (!kPatchReady || !aPatchReady) return
    SegmentedColumn(flat = flat, highlightKey = highlightKey) {
        item(key = "function_jailbreak", visible = kPatchReady && aPatchReady && jailbreakAvailable) {
            SegmentedSwitchItem(
                icon = Icons.Outlined.LockOpen,
                title = stringResource(R.string.settings_jailbreak_mode),
                summary = stringResource(R.string.settings_jailbreak_mode_summary),
                checked = jailbreakEnabled,
                onCheckedChange = onJailbreakChange,
            )
        }

        item(key = "function_hide_service", visible = kPatchReady && aPatchReady) {
            SegmentedSwitchItem(
                icon = Icons.Outlined.VisibilityOff,
                title = hideServiceTitle,
                summary = hideServiceSummary,
                checked = isHideServiceEnabled,
                onCheckedChange = onHideServiceChange,
            )
        }

        item(key = "function_umount") {
            SegmentedNavigationItem(
                icon = Icons.Outlined.FolderOff,
                title = stringResource(R.string.umount_config_title),
                summary = umountServiceSummary,
                onClick = onOpenMountCleanup,
            )
        }
        functionFolkZygiskItems(onOpenPanel = onOpenFolkZygiskPanel)
        functionSettingsHideItems(
            flat = flat,
            kPatchReady = kPatchReady,
            aPatchReady = aPatchReady,
            isKernelSpoofEnabled = isKernelSpoofEnabled,
            onKernelSpoofChange = onKernelSpoofChange,
            kernelSpoofVersion = kernelSpoofVersion,
            onKernelSpoofVersionChange = onKernelSpoofVersionChange,
            kernelSpoofBuildTime = kernelSpoofBuildTime,
            onKernelSpoofBuildTimeChange = onKernelSpoofBuildTimeChange,
            onKernelSpoofSave = onKernelSpoofSave,
            onKernelSpoofRestore = onKernelSpoofRestore,
            isPathHideEnabled = isPathHideEnabled,
            onPathHideChange = onPathHideChange,
            pathHidePaths = pathHidePaths,
            onPathHidePathsChange = onPathHidePathsChange,
            onPathHideSave = onPathHideSave,
            isPathHideUidMode = isPathHideUidMode,
            onPathHideUidModeChange = onPathHideUidModeChange,
            isPathHideFilterSystem = isPathHideFilterSystem,
            onPathHideFilterSystemChange = onPathHideFilterSystemChange,
            selectedUids = selectedUids,
            onUidToggle = onUidToggle,
            isNetIsolateEnabled = isNetIsolateEnabled,
            onNetIsolateChange = onNetIsolateChange,
            niSelectedUids = niSelectedUids,
            onNiUidToggle = onNiUidToggle,
        )
    }
}
