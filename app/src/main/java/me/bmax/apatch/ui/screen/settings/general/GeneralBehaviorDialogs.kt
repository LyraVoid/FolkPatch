package me.bmax.apatch.ui.screen.settings.general

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.folk.ExpressiveDialog
import me.bmax.apatch.ui.component.folk.FolkTextButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomAppTitleDialog(showDialog: MutableState<Boolean>, onTitleChanged: (String) -> Unit) {
    val prefs = APApplication.sharedPreferences
    var customTitle by remember {
        mutableStateOf(prefs.getString("custom_app_title", "FolkPatch") ?: "FolkPatch")
    }

    ExpressiveDialog(
        onDismissRequest = { showDialog.value = false },
        title = { Text(stringResource(R.string.custom_app_title_dialog_title)) },
        text = {
            OutlinedTextField(
                value = customTitle,
                onValueChange = { customTitle = it },
                placeholder = { Text(stringResource(R.string.custom_app_title_dialog_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            FolkTextButton(onClick = {
                val trimmed = customTitle.trim()
                if (trimmed.isNotEmpty()) {
                    prefs.edit { putString("custom_app_title", trimmed) }
                    onTitleChanged(trimmed)
                }
                showDialog.value = false
            }) {
                Text(stringResource(R.string.custom_app_title_dialog_confirm))
            }
        },
        dismissButton = {
            FolkTextButton(onClick = { showDialog.value = false }) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
