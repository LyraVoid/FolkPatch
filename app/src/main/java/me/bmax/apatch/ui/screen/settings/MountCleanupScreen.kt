package me.bmax.apatch.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedPreferenceItem
import me.bmax.apatch.ui.component.folk.ExpressiveDialog
import me.bmax.apatch.ui.component.SegmentedSwitchItem
import me.bmax.apatch.ui.component.folk.FolkSettingsScaffold
import me.bmax.apatch.ui.theme.tokens.FolkDimens
import me.bmax.apatch.util.rootShellForResult
import org.json.JSONObject

@Destination<RootGraph>(wrappers = [me.bmax.apatch.ui.navigation.NavContainerTransformWrapper::class])
@Composable
fun MountCleanupScreen(navigator: DestinationsNavigator) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var config by remember { mutableStateOf<MountCleanupConfig?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var input by rememberSaveable { mutableStateOf("") }
    var addError by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRemoval by rememberSaveable { mutableStateOf<String?>(null) }
    val failureMessage = stringResource(R.string.umount_config_save_failed)
    val savedMessage = stringResource(R.string.umount_config_save_success)

    fun openAdd() {
        input = ""
        addError = null
        showAdd = true
    }

    fun save(updated: MountCleanupConfig, adding: Boolean = false) {
        if (busy) return
        busy = true
        scope.launch {
            val message = try {
                config = withContext(Dispatchers.IO) {
                    val paths = updated.paths.joinToString("\n")
                    val quoted = "'" + paths.replace("'", "'\"'\"'") + "'"
                    mountCleanupCommand("save ${updated.enabled} $quoted")
                    readMountCleanupConfig()
                }
                if (adding) showAdd = false
                savedMessage
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (adding) {
                    addError = error.message ?: failureMessage
                    return@launch
                }
                error.message ?: failureMessage
            } finally {
                busy = false
            }
            snackbar.showSnackbar(message)
        }
    }

    LaunchedEffect(reload) {
        loadError = null
        try {
            config = withContext(Dispatchers.IO) { readMountCleanupConfig() }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            loadError = error.message ?: failureMessage
        }
    }

    val current = config
    FolkSettingsScaffold(
        title = stringResource(R.string.umount_config_title),
        onBack = { navigator.popBackStack() },
        snackbarHostState = snackbar,
    ) {
        item {
            val error = loadError
            when {
                error != null -> SegmentedColumn {
                    item {
                        SegmentedPreferenceItem(
                            title = stringResource(R.string.retry),
                            summary = error,
                            onClick = { reload++ },
                        )
                    }
                }
                current == null -> CircularProgressIndicator(modifier = Modifier.padding(FolkDimens.Size16))
                else -> SegmentedColumn {
                    item("enabled") {
                        SegmentedSwitchItem(
                            icon = Icons.Outlined.FolderOff,
                            title = stringResource(R.string.umount_config_enabled),
                            summary = stringResource(R.string.umount_config_enabled_summary),
                            checked = current.enabled,
                            enabled = !busy,
                            onCheckedChange = { save(current.copy(enabled = it)) },
                        )
                    }
                    item("add") {
                        SegmentedPreferenceItem(
                            icon = Icons.Outlined.Add,
                            title = stringResource(R.string.umount_path_add),
                            summary = if (current.paths.isEmpty()) stringResource(R.string.umount_path_empty) else null,
                            enabled = !busy,
                            onClick = ::openAdd,
                        )
                    }
                    current.paths.forEach { path ->
                        item(path) {
                            SegmentedPreferenceItem(
                                icon = Icons.Outlined.FolderOff,
                                title = path,
                                enabled = !busy,
                                onClick = { pendingRemoval = path },
                                trailing = { Icon(Icons.Outlined.Delete, stringResource(R.string.apm_remove)) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd && current != null) {
        val paths = input.lineSequence().map(String::trim).filter(String::isNotEmpty).distinct().toList()
        val additions = paths - current.paths.toSet()
        ExpressiveDialog(onDismissRequest = { if (!busy) showAdd = false }) {
            Column(Modifier.padding(FolkDimens.Size24), verticalArrangement = Arrangement.spacedBy(FolkDimens.Size16)) {
                Text(stringResource(R.string.umount_path_add), style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it; addError = null },
                    enabled = !busy,
                    label = { Text(stringResource(R.string.umount_path_label)) },
                    supportingText = { Text(addError ?: stringResource(R.string.umount_config_paths_helper)) },
                    isError = addError != null,
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(enabled = !busy, onClick = { showAdd = false }) { Text(stringResource(android.R.string.cancel)) }
                    TextButton(
                        enabled = !busy && additions.isNotEmpty() && additions.all { it.startsWith('/') && it.none(Char::isISOControl) },
                        onClick = { save(current.copy(paths = current.paths + additions), adding = true) },
                    ) { Text(stringResource(R.string.umount_path_add)) }
                }
            }
        }
    }
    pendingRemoval?.let { path ->
        if (current != null) ExpressiveDialog(onDismissRequest = { pendingRemoval = null }) {
            Column(Modifier.padding(FolkDimens.Size24), verticalArrangement = Arrangement.spacedBy(FolkDimens.Size16)) {
                Text(stringResource(R.string.umount_path_remove_title), style = MaterialTheme.typography.headlineSmall)
                Text(path)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { pendingRemoval = null }) { Text(stringResource(android.R.string.cancel)) }
                    TextButton(
                        onClick = { pendingRemoval = null; save(current.copy(paths = current.paths - path)) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text(stringResource(R.string.apm_remove)) }
                }
            }
        }
    }
}

private data class MountCleanupConfig(val enabled: Boolean, val paths: List<String>)

private fun readMountCleanupConfig(): MountCleanupConfig {
    val config = JSONObject(mountCleanupCommand("status"))
    val paths = config.getString("paths").lineSequence().map(String::trim).filter(String::isNotEmpty).distinct().toList()
    return MountCleanupConfig(config.getBoolean("configured"), paths)
}

private fun mountCleanupCommand(arguments: String): String {
    val result = rootShellForResult("${APApplication.APD_PATH} mount-cleanup $arguments")
    check(result.isSuccess) { result.err.joinToString("\n").ifBlank { "apd: ${result.code}" } }
    return result.out.joinToString("\n")
}
