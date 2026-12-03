package me.bmax.apatch.ui.screen.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.bmax.apatch.R
import me.bmax.apatch.core.ui.R as CoreR
import me.bmax.apatch.data.backup.BackupKind
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedPreferenceItem
import me.bmax.apatch.ui.component.folk.ExpressiveConfirmDialog
import me.bmax.apatch.ui.component.folk.FolkIconButton
import me.bmax.apatch.ui.component.folk.FolkSettingsScaffold
import me.bmax.apatch.ui.navigation.Navigator
import me.bmax.apatch.ui.viewmodel.BackupListItem
import me.bmax.apatch.ui.viewmodel.BackupListViewModel
import me.bmax.apatch.ui.viewmodel.BackupNotice
import me.bmax.apatch.ui.viewmodel.BackupTarget
import me.bmax.apatch.util.ui.LocalSnackbarHost
import me.bmax.apatch.util.ui.showToast

@Composable
fun BackupListScreen(navigator: Navigator) {
    val viewModel = viewModel<BackupListViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackBarHost = LocalSnackbarHost.current
    var pendingDelete by remember { mutableStateOf<BackupListItem?>(null) }
    var pendingRestore by remember { mutableStateOf<BackupListItem?>(null) }

    LaunchedEffect(state.notice) {
        val notice = state.notice ?: return@LaunchedEffect
        when (notice) {
            is BackupNotice.Restored -> showToast(
                context,
                R.string.backup_restored,
                notice.name,
            )
            is BackupNotice.Deleted -> showToast(
                context,
                R.string.backup_deleted,
                notice.name,
            )
            is BackupNotice.Failed -> showToast(context, notice.message)
        }
        viewModel.clearNotice()
    }

    FolkSettingsScaffold(
        title = stringResource(R.string.backup_open_list),
        onBack = { navigator.popBackStack() },
        snackbarHostState = snackBarHost,
    ) {
        if (state.loading) {
            item(key = "backup_list_loading") {
                SegmentedColumn {
                    item(key = "loading") {
                        SegmentedPreferenceItem(
                            title = stringResource(R.string.backup_list_loading),
                            enabled = false,
                        )
                    }
                }
            }
        } else {
            item(key = "backup_list_empty_check") {
                if (state.items.isEmpty()) {
                    SegmentedColumn {
                        item(key = "empty") {
                            SegmentedPreferenceItem(
                                title = stringResource(R.string.backup_list_empty),
                                enabled = false,
                            )
                        }
                    }
                }
            }
        }

        BackupKind.entries.forEach { kind ->
            val entries = state.items.filter { it.entry.kind == kind }
            if (entries.isEmpty()) return@forEach
            item(key = "backup_kind_${kind.value}") {
                Column {
                    SegmentedColumn(title = stringResource(kindLabel(kind))) {
                        entries.forEach { item ->
                            item(key = "${item.target}_${item.entry.relativePath}") {
                                SegmentedPreferenceItem(
                                    title = item.entry.displayName,
                                    summary = listOfNotNull(
                                        stringResource(targetLabel(item.target)),
                                        formatSize(item.sizeBytes),
                                        item.entry.marker.takeIf { it.isNotBlank() },
                                    ).joinToString(" · "),
                                    trailing = {
                                        Row {
                                            FolkIconButton(
                                                onClick = {
                                                    if (kind == BackupKind.BOOT) pendingRestore = item
                                                    else viewModel.restore(item)
                                                },
                                                enabled = !state.busy,
                                            ) {
                                                Icon(Icons.Outlined.Restore, contentDescription = stringResource(R.string.backup_action_restore))
                                            }
                                            FolkIconButton(onClick = { pendingDelete = item }, enabled = !state.busy) {
                                                Icon(Icons.Outlined.Delete, contentDescription = stringResource(CoreR.string.core_action_delete))
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                    Spacer(androidx.compose.ui.Modifier.height(me.bmax.apatch.ui.theme.tokens.FolkDimens.Size12))
                }
            }
        }
    }

    pendingRestore?.let { item ->
        ExpressiveConfirmDialog(
            title = stringResource(R.string.backup_restore_image_title),
            message = stringResource(R.string.backup_restore_image_message, item.entry.displayName),
            confirmText = stringResource(R.string.backup_action_restore),
            dismissText = stringResource(android.R.string.cancel),
            confirmEnabled = !state.busy,
            onConfirm = {
                viewModel.restore(item)
                pendingRestore = null
            },
            onDismiss = { pendingRestore = null },
        )
    }
    pendingDelete?.let { item ->
        ExpressiveConfirmDialog(
            title = stringResource(R.string.backup_delete_title),
            message = item.entry.displayName,
            confirmText = stringResource(CoreR.string.core_action_delete),
            dismissText = stringResource(android.R.string.cancel),
            confirmEnabled = !state.busy,
            onConfirm = {
                viewModel.delete(item)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun kindLabel(kind: BackupKind): Int = when (kind) {
    BackupKind.MODULE -> R.string.backup_kind_module
    BackupKind.ALLOWLIST -> R.string.backup_kind_allowlist
    BackupKind.BOOT -> R.string.backup_kind_boot
}

@Composable
private fun targetLabel(target: BackupTarget): Int = when (target) {
    BackupTarget.LOCAL -> R.string.backup_target_local
    BackupTarget.WEBDAV -> R.string.backup_target_webdav
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1024L * 1024 * 1024 -> "%.1f GB".format(bytes / (1024.0 * 1024 * 1024))
    bytes >= 1024L * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024))
    bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
