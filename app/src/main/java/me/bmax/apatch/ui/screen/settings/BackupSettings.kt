package me.bmax.apatch.ui.screen.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SegmentedCheckboxItem
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedPreferenceItem
import me.bmax.apatch.ui.component.SegmentedSwitchItem
import me.bmax.apatch.ui.component.SegmentedTextFieldItem
import me.bmax.apatch.ui.viewmodel.BackupUiState
import me.bmax.apatch.ui.viewmodel.BackupViewModel
import me.bmax.apatch.ui.viewmodel.WebDavTestState
import me.bmax.apatch.util.ui.showToast

@Composable
fun BackupSettingsContent(
    onOpenList: () -> Unit,
    onBrowse: () -> Unit,
    flat: Boolean = false,
    highlightKey: String? = null,
) {
    val viewModel = viewModel<BackupViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.outcome) {
        val outcome = state.outcome ?: return@LaunchedEffect
        showToast(
            context,
            context.getString(
                R.string.backup_result,
                outcome.written,
                outcome.skipped,
                outcome.failed,
            ),
        )
        viewModel.clearOutcome()
    }
    LaunchedEffect(state.error) {
        val error = state.error ?: return@LaunchedEffect
        showToast(context, error)
        viewModel.clearError()
    }
    LaunchedEffect(state.testState) {
        when (state.testState) {
            WebDavTestState.SUCCESS -> {
                showToast(context, context.getString(R.string.backup_webdav_test_success))
                viewModel.clearTestResult()
            }
            WebDavTestState.FAILED -> {
                showToast(context, context.getString(R.string.backup_webdav_test_failed))
                viewModel.clearTestResult()
            }
            else -> Unit
        }
    }

    SegmentedColumn(title = stringResource(R.string.backup_section_targets), flat = flat, highlightKey = highlightKey) {
        item(key = "backup_local") {
            SegmentedSwitchItem(
                icon = Icons.Outlined.Save,
                title = stringResource(R.string.backup_local_enabled),
                summary = stringResource(R.string.backup_local_summary),
                checked = state.localEnabled,
                onCheckedChange = viewModel::setLocalEnabled,
            )
        }
        item(key = "backup_webdav") {
            SegmentedSwitchItem(
                icon = Icons.Outlined.Cloud,
                title = stringResource(R.string.backup_webdav_enabled),
                checked = state.webDavEnabled,
                onCheckedChange = viewModel::setWebDavEnabled,
            )
        }
        item(key = "backup_open_dir") {
            SegmentedPreferenceItem(
                icon = Icons.Outlined.FolderOpen,
                title = stringResource(R.string.backup_open_folder),
                onClick = { openDownloads(context) },
            )
        }
        item(key = "backup_before_flash") {
            SegmentedSwitchItem(
                icon = Icons.Outlined.RestartAlt,
                title = stringResource(R.string.backup_before_flash),
                summary = stringResource(R.string.backup_before_flash_summary),
                checked = state.backupBeforeFlash,
                onCheckedChange = viewModel::setBackupBeforeFlash,
            )
        }
    }

    SegmentedColumn(title = stringResource(R.string.backup_section_content), flat = flat, highlightKey = highlightKey) {
        item(key = "backup_modules") {
            SegmentedSwitchItem(
                icon = Icons.Outlined.Widgets,
                title = stringResource(R.string.backup_modules),
                summary = stringResource(R.string.backup_modules_summary),
                checked = state.modulesEnabled,
                onCheckedChange = viewModel::setModulesEnabled,
            )
        }
        item(key = "backup_allowlist") {
            SegmentedSwitchItem(
                icon = Icons.Outlined.Security,
                title = stringResource(R.string.backup_allowlist),
                checked = state.allowlistEnabled,
                onCheckedChange = viewModel::setAllowlistEnabled,
            )
        }
    }

    if (state.partitionsLoaded) {
        SegmentedColumn(title = stringResource(R.string.backup_partitions), flat = flat, highlightKey = highlightKey) {
            if (state.availablePartitions.isEmpty()) {
                item(key = "backup_no_partitions") {
                    SegmentedPreferenceItem(
                        icon = Icons.Outlined.Storage,
                        title = stringResource(R.string.backup_no_partitions),
                        enabled = false,
                    )
                }
            }
            state.availablePartitions.forEach { partition ->
                item(key = "backup_partition_$partition") {
                    val (title, summary) = partitionLabels(partition)
                    SegmentedCheckboxItem(
                        icon = Icons.Outlined.Storage,
                        title = title,
                        summary = summary,
                        checked = partition in state.selectedPartitions,
                        onCheckedChange = { viewModel.setPartitionEnabled(partition, it) },
                    )
                }
            }
        }
    }

    SegmentedColumn(flat = flat, highlightKey = highlightKey) {
        item(key = "backup_now") {
            SegmentedPreferenceItem(
                icon = Icons.Outlined.PlayArrow,
                title = stringResource(
                    if (state.busy) R.string.backup_running else R.string.backup_now,
                ),
                enabled = state.canBackup && !state.busy,
                onClick = viewModel::backupNow,
            )
        }
        item(key = "backup_list") {
            SegmentedPreferenceItem(
                icon = Icons.Outlined.History,
                title = stringResource(R.string.backup_open_list),
                onClick = onOpenList,
            )
        }
    }

    if (state.webDavEnabled) {
        WebDavSettingsSection(viewModel = viewModel, state = state, flat = flat, onBrowse = onBrowse)
    }
}

@Composable
private fun WebDavSettingsSection(
    viewModel: BackupViewModel,
    state: BackupUiState,
    flat: Boolean,
    onBrowse: () -> Unit,
) {
    var password by remember { mutableStateOf("") }

    SegmentedColumn(title = stringResource(R.string.backup_section_webdav), flat = flat) {
        item(key = "backup_webdav_url") {
            SegmentedTextFieldItem(
                value = state.webDavUrl,
                onValueChange = viewModel::setWebDavUrl,
                label = stringResource(R.string.backup_webdav_url),
                placeholder = "https://",
            )
        }
        item(key = "backup_webdav_user") {
            SegmentedTextFieldItem(
                value = state.webDavUsername,
                onValueChange = viewModel::setWebDavUsername,
                label = stringResource(R.string.backup_webdav_username),
            )
        }
        item(key = "backup_webdav_password") {
            SegmentedTextFieldItem(
                value = password,
                onValueChange = {
                    password = it
                    viewModel.setWebDavPassword(it)
                },
                label = stringResource(R.string.backup_webdav_password),
                visualTransformation = PasswordVisualTransformation(),
                supportingContent = if (state.webDavPasswordSet && password.isEmpty()) {
                    { Text(stringResource(R.string.backup_webdav_password_set)) }
                } else null,
            )
        }
        item(key = "backup_webdav_path") {
            SegmentedTextFieldItem(
                value = state.webDavPath,
                onValueChange = viewModel::setWebDavPath,
                label = stringResource(R.string.backup_webdav_path),
                placeholder = "/",
            )
        }
        item(key = "backup_webdav_test") {
            SegmentedPreferenceItem(
                icon = Icons.Outlined.Cloud,
                title = stringResource(
                    if (state.testState == WebDavTestState.RUNNING) {
                        R.string.backup_webdav_testing
                    } else {
                        R.string.backup_webdav_test
                    },
                ),
                enabled = state.webDavUrl.isNotBlank() && state.testState != WebDavTestState.RUNNING,
                trailing = if (state.testState == WebDavTestState.SUCCESS) {
                    {
                        Text(
                            text = stringResource(R.string.backup_webdav_test_success),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else null,
                onClick = viewModel::testWebDav,
            )
        }
        item(key = "backup_webdav_browse") {
            SegmentedPreferenceItem(
                icon = Icons.Outlined.FolderOpen,
                title = stringResource(R.string.backup_webdav_browse),
                enabled = state.webDavUrl.isNotBlank(),
                onClick = onBrowse,
            )
        }
    }
}

@Composable
private fun partitionLabels(partition: String): Pair<String, String?> = when (partition) {
    "boot" -> stringResource(R.string.backup_partition_boot) to
        stringResource(R.string.backup_partition_boot_summary)
    "init_boot" -> stringResource(R.string.backup_partition_init_boot) to
        stringResource(R.string.backup_partition_init_boot_summary)
    "vendor_boot" -> stringResource(R.string.backup_partition_vendor_boot) to
        stringResource(R.string.backup_partition_vendor_boot_summary)
    else -> partition to null
}

private fun openDownloads(context: android.content.Context) {
    val intent = android.content.Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS)
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
