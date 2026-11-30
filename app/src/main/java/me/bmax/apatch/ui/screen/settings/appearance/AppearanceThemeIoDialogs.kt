package me.bmax.apatch.ui.screen.settings.appearance

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.FilePickerDialog
import me.bmax.apatch.ui.component.LoadingDialogHandle
import me.bmax.apatch.ui.component.rememberThemeImportRequest
import me.bmax.apatch.ui.theme.ThemeMetadata
import me.bmax.apatch.ui.theme.ThemeManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceThemeIoDialogs(
    showExportDialog: MutableState<Boolean>,
    showFilePicker: MutableState<Boolean>,
    snackBarHost: SnackbarHostState,
    loadingDialog: LoadingDialogHandle,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingExport by remember { mutableStateOf<ThemeMetadata?>(null) }
    val createTheme = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri: Uri? ->
        val metadata = pendingExport
        pendingExport = null
        if (uri != null && metadata != null) {
            scope.launch {
                loadingDialog.show()
                val success = ThemeManager.exportTheme(context, uri, metadata)
                loadingDialog.hide()
                snackBarHost.showSnackbar(
                    if (success) {
                        context.getString(R.string.settings_theme_saved) + ": " + uri
                    } else {
                        context.getString(R.string.settings_theme_save_failed)
                    },
                )
            }
        }
    }
    val requestImport = rememberThemeImportRequest { result ->
        scope.launch {
            snackBarHost.showSnackbar(
                if (result.isSuccess) context.getString(R.string.settings_theme_imported)
                else context.getString(R.string.settings_theme_import_failed) + ": " +
                    result.exceptionOrNull()?.message.orEmpty(),
            )
        }
    }

    if (showExportDialog.value) {
        ThemeExportDialog(
            showDialog = showExportDialog,
            onConfirm = { metadata ->
                pendingExport = metadata
                val safeName = metadata.name.replace(Regex("""[\\/:*?"<>|]"""), "_")
                createTheme.launch("$safeName.fpt")
            },
        )
    }

    if (showFilePicker.value) {
        FilePickerDialog(
            onDismissRequest = { showFilePicker.value = false },
            onFileSelected = { file ->
                showFilePicker.value = false
                requestImport(android.net.Uri.fromFile(file))
            },
        )
    }
}
