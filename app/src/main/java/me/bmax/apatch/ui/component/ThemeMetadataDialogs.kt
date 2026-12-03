package me.bmax.apatch.ui.component

import me.bmax.apatch.ui.component.folk.FolkTextButton

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.TabletAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import me.bmax.apatch.R
import me.bmax.apatch.ui.theme.ThemeMetadata
import me.bmax.apatch.ui.theme.tokens.ContinuousCornerShape

@Composable
fun ThemeMetadataSummary(metadata: ThemeMetadata, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (metadata.name.isNotBlank()) {
            Text(
                metadata.name,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val typeLabel = when (metadata.type) {
                "phone" -> stringResource(R.string.theme_type_phone)
                "tablet" -> stringResource(R.string.theme_type_tablet)
                else -> metadata.type
            }
            Surface(
                shape = ContinuousCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (metadata.type == "phone" || metadata.type == "tablet") {
                        Icon(
                            if (metadata.type == "tablet") {
                                Icons.Outlined.TabletAndroid
                            } else {
                                Icons.Outlined.PhoneAndroid
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(typeLabel, style = MaterialTheme.typography.labelMedium)
                }
            }
            if (metadata.version.isNotBlank()) {
                Text(
                    stringResource(R.string.theme_store_version, metadata.version),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (metadata.author.isNotBlank()) {
            ThemeMetadataRow(stringResource(R.string.theme_author), metadata.author)
        }
        if (metadata.description.isNotBlank()) {
            Text(
                metadata.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ThemeMetadataRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun ThemeMetadataEditor(
    initial: ThemeMetadata,
    onDismiss: () -> Unit,
    onExport: (ThemeMetadata) -> Unit,
) {
    var metadata by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.theme_export_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    metadata.name,
                    { metadata = metadata.copy(name = it) },
                    label = { Text(stringResource(R.string.theme_name)) },
                    singleLine = true,
                )
                ThemeDeviceTypeSelector(metadata.type) { metadata = metadata.copy(type = it) }
                OutlinedTextField(
                    metadata.version,
                    { metadata = metadata.copy(version = it) },
                    label = { Text(stringResource(R.string.theme_version)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    metadata.author,
                    { metadata = metadata.copy(author = it) },
                    label = { Text(stringResource(R.string.theme_author)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    metadata.description,
                    { metadata = metadata.copy(description = it) },
                    label = { Text(stringResource(R.string.theme_description)) },
                )
            }
        },
        confirmButton = {
            FolkTextButton(
                onClick = { onExport(metadata) },
                enabled = metadata.name.isNotBlank(),
            ) {
                Text(stringResource(R.string.theme_export_action))
            }
        },
        dismissButton = {
            FolkTextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
private fun ThemeDeviceTypeSelector(type: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup()) {
        listOf(
            Triple("phone", Icons.Outlined.PhoneAndroid, R.string.theme_type_phone),
            Triple("tablet", Icons.Outlined.TabletAndroid, R.string.theme_type_tablet),
        ).forEachIndexed { index, (value, icon, label) ->
            val isSelected = type == value
            Surface(
                onClick = { onSelect(value) },
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .semantics {
                        role = Role.RadioButton
                        selected = isSelected
                    },
                shape = if (index == 0) {
                    ContinuousCornerShape(topStart = 16.dp, bottomStart = 16.dp)
                } else {
                    ContinuousCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
                },
                color = if (isSelected) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                },
                contentColor = if (isSelected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                border = BorderStroke(
                    1.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                ),
            ) {
                Row(
                    Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
                    if (isSelected) {
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
