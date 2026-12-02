package me.bmax.apatch.ui.component

import android.net.Uri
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.TabletAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import me.bmax.apatch.R
import me.bmax.apatch.ui.theme.PreparedTheme
import me.bmax.apatch.ui.theme.ThemeImportService
import me.bmax.apatch.ui.theme.ThemeMetadata
import me.bmax.apatch.ui.theme.ThemePart
import me.bmax.apatch.ui.ThemePreviewActivity
import me.bmax.apatch.ui.theme.ThemeSelection
import me.bmax.apatch.ui.theme.tokens.ContinuousCornerShape

@Composable
fun rememberThemeImportRequest(
    directRead: Boolean = false,
    onDismiss: () -> Unit = {},
    onResult: (Result<Unit>) -> Unit,
): (Uri) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<PreparedTheme?>(null) }
    var busy by remember { mutableStateOf(false) }
    var disposed by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose {
            disposed = true
            if (!busy) pending?.close()
        }
    }
    pending?.let { theme ->
        ThemeImportDialog(
            theme = theme,
            busy = busy,
            onDismiss = {
                if (!busy) {
                    pending = null
                    theme.close()
                    onDismiss()
                }
            },
            onPreview = { selection ->
                ThemePreviewActivity.start(context, theme.directory, selection)
            },
            onApply = { selection ->
                if (!busy) {
                    scope.launch {
                        busy = true
                        try {
                            val result = ThemeImportService.apply(context.applicationContext, theme, selection)
                            onResult(result)
                        } finally {
                            pending = null
                            theme.close()
                            busy = false
                        }
                    }
                }
            },
        )
    }
    return { uri ->
        if (!busy) {
            scope.launch {
                busy = true
                try {
                    val result = if (directRead) ThemeImportService.preparePreview(context.applicationContext, uri)
                    else ThemeImportService.prepare(context.applicationContext, uri)
                    result
                        .onSuccess {
                            pending?.close()
                            pending = it
                        }
                        .onFailure { onResult(Result.failure(it)) }
                } finally {
                    busy = false
                    if (disposed) {
                        pending?.close()
                        pending = null
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeImportDialog(
    theme: PreparedTheme,
    busy: Boolean,
    onDismiss: () -> Unit,
    onPreview: (ThemeSelection) -> Unit,
    onApply: (ThemeSelection) -> Unit,
) {
    var selected by remember(theme) { mutableStateOf(theme.available) }
    val allSelected = selected.size == theme.available.size
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fpt_import_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                theme.previewFile?.let {
                    AsyncImage(
                        model = it,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(ContinuousCornerShape(20.dp)),
                    )
                }
                ThemeMetadataSummary(theme.metadata)
                Text(
                    stringResource(R.string.fpt_resources, theme.resourceCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (theme.available.isNotEmpty()) {
                    Column(
                        Modifier.selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(R.string.fpt_parts),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            TextButton(onClick = {
                                selected = if (allSelected) emptySet() else theme.available
                            }) {
                                Text(
                                    stringResource(
                                        if (allSelected) R.string.fpt_select_none
                                        else R.string.fpt_select_all,
                                    ),
                                )
                            }
                        }
                        ThemePartOrder.filter { it in theme.available }.forEach { part ->
                            ThemePartRow(part, part in selected) { checked ->
                                selected = if (checked) selected + part else selected - part
                            }
                        }
                    }
                }
                if (theme.warnings.isNotEmpty()) {
                    Text(
                        theme.warnings.joinToString("\n"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onApply(ThemeSelection(selected)) },
                enabled = !busy && selected.isNotEmpty(),
            ) {
                Text(stringResource(R.string.my_themes_apply))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss, enabled = !busy) {
                    Text(stringResource(android.R.string.cancel))
                }
                TextButton(
                    onClick = { onPreview(ThemeSelection(selected)) },
                    enabled = !busy,
                ) {
                    Text(stringResource(R.string.theme_preview_action))
                }
            }
        },
    )
}

private val ThemePartOrder = listOf(
    ThemePart.COLORS,
    ThemePart.INTERFACE,
    ThemePart.MAIN_BACKGROUND,
    ThemePart.PAGE_BACKGROUNDS,
    ThemePart.SURFACES,
    ThemePart.FONT,
    ThemePart.HOME_LAYOUT,
    ThemePart.NAV_ICONS,
    ThemePart.MUSIC,
    ThemePart.SOUND,
    ThemePart.LANGUAGE,
)

@Composable
private fun ThemePartRow(part: ThemePart, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(ContinuousCornerShape(12.dp))
            .selectable(selected = checked, role = Role.Checkbox) { onChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(part.labelRes), style = MaterialTheme.typography.bodyLarge)
            part.noteRes?.let {
                Text(
                    stringResource(it),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Checkbox(checked = checked, onCheckedChange = null)
    }
}

private val ThemePart.labelRes: Int
    get() = when (this) {
        ThemePart.MAIN_BACKGROUND -> R.string.fpt_part_main_background
        ThemePart.PAGE_BACKGROUNDS -> R.string.fpt_part_page_backgrounds
        ThemePart.SURFACES -> R.string.fpt_part_surfaces
        ThemePart.FONT -> R.string.fpt_part_font
        ThemePart.HOME_LAYOUT -> R.string.fpt_part_home_layout
        ThemePart.NAV_ICONS -> R.string.fpt_part_nav_icons
        ThemePart.MUSIC -> R.string.fpt_part_music
        ThemePart.SOUND -> R.string.fpt_part_sound
        ThemePart.COLORS -> R.string.fpt_part_colors
        ThemePart.INTERFACE -> R.string.fpt_part_interface
        ThemePart.LANGUAGE -> R.string.fpt_part_language
    }

private val ThemePart.noteRes: Int?
    get() = when (this) {
        ThemePart.FONT, ThemePart.HOME_LAYOUT -> R.string.fpt_part_replace_note
        ThemePart.LANGUAGE -> R.string.fpt_part_language_note
        else -> null
    }
