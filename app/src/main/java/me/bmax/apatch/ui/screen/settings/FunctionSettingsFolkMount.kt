package me.bmax.apatch.ui.screen.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import me.bmax.apatch.R
import me.bmax.apatch.mount.FolkMountMode
import me.bmax.apatch.mount.FolkMountProvider
import me.bmax.apatch.mount.FolkMountStore
import me.bmax.apatch.ui.component.SegmentedChoiceMenu
import me.bmax.apatch.ui.component.SegmentedColumnScope
import me.bmax.apatch.util.ui.LocalSnackbarHost

internal fun SegmentedColumnScope.functionFolkMountItem() {
    item(key = "function_folk_mount") {
        FolkMountItem()
    }
}

@Composable
private fun FolkMountItem() {
    val state by FolkMountStore.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbar = LocalSnackbarHost.current

    LaunchedEffect(Unit) { FolkMountStore.refresh() }
    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(context.getString(it)) }
    }

    val status = state.status
    val available = status != null && !state.readError
    val mode = status?.configuredMode
    val modeLabel: @Composable (FolkMountMode) -> String = { mode ->
        stringResource(
            when (mode) {
                FolkMountMode.AUTO -> R.string.settings_folk_mount_mode_auto
                FolkMountMode.BUILTIN -> R.string.settings_folk_mount_mode_builtin
                FolkMountMode.METAMODULE -> R.string.settings_folk_mount_mode_metamodule
                FolkMountMode.OFF -> R.string.settings_folk_mount_mode_off
            }
        )
    }
    val summary = when {
        state.busy && status == null -> stringResource(R.string.settings_folk_mount_summary)
        !available -> stringResource(R.string.settings_folk_mount_unavailable_summary)
        else -> {
            val base = stringResource(
                when (mode) {
                    FolkMountMode.AUTO -> R.string.settings_folk_mount_mode_auto_summary
                    FolkMountMode.BUILTIN -> R.string.settings_folk_mount_mode_builtin_summary
                    FolkMountMode.METAMODULE -> R.string.settings_folk_mount_mode_metamodule_summary
                    FolkMountMode.OFF -> R.string.settings_folk_mount_mode_off_summary
                    null -> R.string.settings_folk_mount_summary
                }
            )
            val bootLine = when (status.bootProvider) {
                FolkMountProvider.BUILTIN -> stringResource(
                    R.string.settings_folk_mount_boot_provider,
                    stringResource(R.string.settings_folk_mount_provider_builtin),
                )

                FolkMountProvider.METAMODULE -> stringResource(
                    R.string.settings_folk_mount_boot_provider,
                    stringResource(R.string.settings_folk_mount_provider_metamodule),
                )

                FolkMountProvider.NONE -> stringResource(R.string.settings_folk_mount_provider_none)
                null -> stringResource(R.string.settings_folk_mount_boot_provider_unknown)
            }
            val compatHint = if (mode == FolkMountMode.BUILTIN && status.metamoduleEnabled) {
                stringResource(R.string.settings_folk_mount_metamodule_compat_hint)
            } else {
                null
            }
            listOfNotNull(
                base,
                bootLine,
                stringResource(R.string.settings_folk_mount_reboot_hint),
                compatHint,
            ).joinToString("\n")
        }
    }

    SegmentedChoiceMenu(
        icon = Icons.Outlined.Layers,
        title = stringResource(R.string.settings_folk_mount),
        choices = FolkMountMode.entries.map { it to modeLabel(it) },
        selected = mode,
        summary = summary,
        enabled = available && !state.busy,
        onSelect = { selected -> scope.launch { FolkMountStore.refresh(selected) } },
    )
}
