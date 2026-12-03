package me.bmax.apatch.ui.screen.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import me.bmax.apatch.R
import me.bmax.apatch.sui.SuiAction
import me.bmax.apatch.sui.SuiStore
import me.bmax.apatch.ui.component.ConfirmResult
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedSwitchItem
import me.bmax.apatch.ui.component.SegmentedNavigationItem
import me.bmax.apatch.ui.component.rememberConfirmDialog
import me.bmax.apatch.util.ui.LocalSnackbarHost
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
    onOpenSuiPermissions: () -> Unit,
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

    val suiState by SuiStore.state.collectAsStateWithLifecycle()
    val suiScope = rememberCoroutineScope()
    val suiContext = LocalContext.current
    val suiSnackbar = LocalSnackbarHost.current
    val suiConfirm = rememberConfirmDialog()
    val suiConfirmTitle = stringResource(R.string.sui_confirm_title)
    val suiConfirmBody = suiState.status?.let { status ->
        stringResource(
            R.string.sui_confirm_body,
            stringResource(zygiskStateRes(status)),
            status.payloadVersion.ifBlank { stringResource(R.string.sui_not_installed) },
        )
    }
    LaunchedEffect(Unit) { SuiStore.refresh() }
    LaunchedEffect(suiState.message) {
        suiState.message?.let { suiSnackbar.showSnackbar(suiContext.getString(it)) }
    }

    SegmentedColumn(
        title = stringResource(R.string.settings_section_function_root),
        flat = flat,
        highlightKey = highlightKey,
    ) {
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
        functionFolkMountItem()
        functionFolkZygiskItems(onOpenPanel = onOpenFolkZygiskPanel)
        functionSuiItems(
            state = suiState,
            onEnable = {
                suiScope.launch {
                    if (suiConfirm.awaitConfirm(
                            title = suiConfirmTitle,
                            content = suiConfirmBody.orEmpty(),
                        ) is ConfirmResult.Confirmed
                    ) {
                        SuiStore.refresh(SuiAction.Enable)
                    }
                }
            },
            onDisable = { suiScope.launch { SuiStore.refresh(SuiAction.Disable) } },
            onRepair = { suiScope.launch { SuiStore.refresh(SuiAction.Repair) } },
            onOpenPermissions = onOpenSuiPermissions,
        )
    }

    SegmentedColumn(
        title = stringResource(R.string.settings_section_function_hide),
        flat = flat,
        highlightKey = highlightKey,
    ) {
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
