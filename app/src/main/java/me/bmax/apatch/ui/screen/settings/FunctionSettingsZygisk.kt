package me.bmax.apatch.ui.screen.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.ConfirmResult
import me.bmax.apatch.ui.component.SegmentedColumnScope
import me.bmax.apatch.ui.component.SegmentedNavigationItem
import me.bmax.apatch.ui.component.SegmentedSwitchItem
import me.bmax.apatch.ui.component.rememberConfirmDialog
import me.bmax.apatch.util.ui.LocalSnackbarHost
import me.bmax.apatch.zygisk.FolkZygiskStore
import me.bmax.apatch.zygisk.PanelAction

/**
 * The switch reflects the next-boot selection; the panel reports what is actually injecting.
 * Both read the same store, and the panel is the only place that exposes recovery actions.
 */
internal fun SegmentedColumnScope.functionFolkZygiskItems(
    onOpenPanel: () -> Unit,
) {
    item(key = "function_folk_zygisk") {
        FolkZygiskSwitchItem()
    }
    item(key = "function_folk_zygisk_panel") {
        FolkZygiskPanelItem(onOpenPanel)
    }
}

@Composable
private fun FolkZygiskPanelItem(onOpenPanel: () -> Unit) {
    val state by FolkZygiskStore.state.collectAsStateWithLifecycle()
    val blocked = state.status?.startupBlocked == true
    SegmentedNavigationItem(
        icon = Icons.Outlined.Tune,
        title = stringResource(R.string.settings_folk_zygisk_panel),
        summary = stringResource(
            if (blocked) R.string.folkzygisk_recover_summary else R.string.settings_folk_zygisk,
        ),
        onClick = onOpenPanel,
    )
}

@Composable
private fun FolkZygiskSwitchItem() {
    val state by FolkZygiskStore.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbar = LocalSnackbarHost.current
    val confirm = rememberConfirmDialog()
    val status = state.status
    val panel = state.panel
    val checked = status?.enabled == true
    val action = if (checked) PanelAction.Disable else PanelAction.Enable
    val title = stringResource(action.title)
    val consequence = stringResource(action.consequence)
    val phaseTitle = stringResource(panel?.phase?.title ?: R.string.folkzygisk_loading)
    val nextBoot = stringResource(
        if (checked) R.string.folkzygisk_next_enabled else R.string.folkzygisk_next_disabled,
    )
    // Pending already says "next boot: enabled"; do not repeat that line below it.
    val summary = buildString {
        if (panel?.phase != me.bmax.apatch.zygisk.Phase.Pending) append(phaseTitle).append('\n')
        append(nextBoot)
    }

    LaunchedEffect(Unit) { FolkZygiskStore.refresh() }
    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(context.getString(it)) }
    }

    SegmentedSwitchItem(
        icon = Icons.Outlined.Code,
        title = stringResource(R.string.settings_folk_zygisk),
        summary = summary,
        checked = checked,
        enabled = !state.busy && panel?.canToggle == true,
        onCheckedChange = { requested ->
            scope.launch {
                if (confirm.awaitConfirm(title = title, content = consequence) is ConfirmResult.Confirmed) {
                    FolkZygiskStore.refresh(if (requested) PanelAction.Enable else PanelAction.Disable)
                }
            }
        },
    )
}
