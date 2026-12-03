package me.bmax.apatch.ui.component

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import me.bmax.apatch.ui.component.folk.FolkDialogSurface
import me.bmax.apatch.ui.theme.tokens.FolkShape

data class ModuleInfoData(
    val name: String = "",
    val version: String = "",
    val author: String = "",
    val description: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundOptionsDialog(
    showDialog: Boolean,
    onDismiss: () -> Unit,
    title: String,

    selectLabel: String,
    clearLabel: String,
    hasExisting: Boolean = true,
    showBannerSection: Boolean = true,
    onSelectImage: () -> Unit,
    onClearImage: () -> Unit,
    onRestoreDefault: (() -> Unit)? = null,
    restoreLabel: String = "",

    customInfoTitle: String = "",
    customInfoNameLabel: String = "",
    customInfoVersionLabel: String = "",
    customInfoAuthorLabel: String = "",
    customInfoDescriptionLabel: String = "",
    saveLabel: String = "",
    resetLabel: String = "",

    initialModuleInfo: ModuleInfoData = ModuleInfoData(),

    hasSavedCustomInfo: Boolean = false,

    moduleInfoBusy: Boolean = false,
    onSaveModuleInfo: ((ModuleInfoData) -> Unit)? = null,
    onResetModuleInfo: (() -> Unit)? = null,
) {
    if (showDialog) {

        val scheme = MaterialTheme.colorScheme
        MaterialTheme(
            colorScheme = scheme.copy(
                surface = scheme.surface.copy(alpha = 1f),
                secondaryContainer = scheme.secondaryContainer.copy(alpha = 1f),
                surfaceContainer = scheme.surfaceContainer.copy(alpha = 1f),
            )
        ) {
            FolkDialogSurface(
                onDismissRequest = onDismiss,
                width = 320.dp,
                shape = FolkShape.Corner20,
            ) {
                Column(modifier = Modifier.padding(24.dp)) {

                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                    ) {

                        if (showBannerSection) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {

                                FilledTonalButton(
                                    onClick = {
                                        onDismiss()
                                        onSelectImage()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = FolkShape.Corner16,
                                ) {
                                    Icon(
                                        Icons.Outlined.Image,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = selectLabel,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }

                                if (onRestoreDefault != null) {
                                    FilledTonalButton(
                                        onClick = {
                                            onDismiss()
                                            onRestoreDefault()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        shape = FolkShape.Corner16,
                                    ) {
                                        Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Text(text = restoreLabel, modifier = Modifier.padding(start = 8.dp))
                                    }
                                }

                                if (hasExisting) {
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onClearImage()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        shape = FolkShape.Corner16,
                                    ) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = clearLabel,
                                            modifier = Modifier.padding(start = 8.dp),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(top = 20.dp, bottom = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }

                        if (onSaveModuleInfo != null && onResetModuleInfo != null) {

                            Text(
                                text = customInfoTitle,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                            )

                            var draft by remember(initialModuleInfo) { mutableStateOf(initialModuleInfo) }

                            val textFieldShape = FolkShape.CornerFull

                            OutlinedTextField(
                                value = draft.name,
                                onValueChange = { draft = draft.copy(name = it) },
                                label = { Text(customInfoNameLabel) },
                                singleLine = true,
                                shape = textFieldShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            )

                            OutlinedTextField(
                                value = draft.version,
                                onValueChange = { draft = draft.copy(version = it) },
                                label = { Text(customInfoVersionLabel) },
                                singleLine = true,
                                shape = textFieldShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            )

                            OutlinedTextField(
                                value = draft.author,
                                onValueChange = { draft = draft.copy(author = it) },
                                label = { Text(customInfoAuthorLabel) },
                                singleLine = true,
                                shape = textFieldShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            )

                            OutlinedTextField(
                                value = draft.description,
                                onValueChange = { draft = draft.copy(description = it) },
                                label = { Text(customInfoDescriptionLabel) },
                                maxLines = 2,
                                shape = textFieldShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                            )

                            val hasChanges = draft != initialModuleInfo
                            val hasNonBlank = draft.name.isNotBlank() || draft.version.isNotBlank() ||
                                draft.author.isNotBlank() || draft.description.isNotBlank()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = onDismiss) {
                                    Text(stringResource(android.R.string.cancel))
                                }
                                TextButton(
                                    onClick = onResetModuleInfo,
                                    enabled = !moduleInfoBusy && (hasChanges || hasSavedCustomInfo),
                                    colors = ButtonDefaults.textButtonColors(),
                                ) {
                                    Text(resetLabel)
                                }
                                TextButton(
                                    onClick = { onSaveModuleInfo(draft) },
                                    enabled = !moduleInfoBusy && hasNonBlank && hasChanges,
                                    colors = ButtonDefaults.textButtonColors(),
                                ) {
                                    Text(saveLabel)
                                }
                            }
                        } else {

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = onDismiss) {
                                    Text(stringResource(android.R.string.cancel))
                                }
                            }
                        }
                    }
                }

            }
        }
    }
}
