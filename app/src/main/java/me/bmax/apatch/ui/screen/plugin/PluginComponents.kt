package me.bmax.apatch.ui.screen.plugin

import me.bmax.apatch.ui.component.folk.FolkTextButton

import me.bmax.apatch.ui.component.folk.FolkFilledTonalButton

import me.bmax.apatch.ui.theme.tokens.FolkColors
import me.bmax.apatch.ui.theme.tokens.FolkDimens

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.*
import me.bmax.apatch.ui.component.folk.FolkDialogSurface
import me.bmax.apatch.ui.component.folk.FolkStateView
import me.bmax.apatch.ui.theme.DisplaySettings
import me.bmax.apatch.ui.viewmodel.PluginViewModel
import me.bmax.apatch.util.pickLocalizedString

@Composable
fun PluginCard(
    plugin: PluginViewModel.PluginInfo,
    pending: Boolean,
    expanded: Boolean,
    onExpandToggle: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onRun: () -> Unit,
    onConfig: () -> Unit,
    onViewLog: () -> Unit,
    onRemove: () -> Unit,
) {
    val prefs = APApplication.sharedPreferences
    val fold = prefs.getBoolean("fold_system_module", true)
    val more = prefs.getBoolean("show_more_module_info", true)
    val iconOnly = prefs.getBoolean("simple_list_bottom_bar", false)
    val actionable = !pending && plugin.error == null
    val haptic = LocalHapticFeedback.current
    PluginCardVisual(plugin, { if (fold) onExpandToggle() }) { custom ->
        Column(Modifier.fillMaxWidth().padding(FolkDimens.Size16)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    if (more) {
                        ModuleLabel(text = plugin.id, containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.height(FolkDimens.Size8))
                    }
                    Text(custom?.name?.takeIf { it.isNotBlank() } ?: plugin.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (more) {
                        Spacer(Modifier.height(FolkDimens.Size2))
                        Text("${stringResource(R.string.apm_version)}: ${custom?.version?.takeIf { it.isNotBlank() } ?: plugin.version}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(FolkDimens.Size2))
                        Text("${stringResource(R.string.apm_author)}: ${custom?.author?.takeIf { it.isNotBlank() } ?: plugin.author}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                ExpressiveSwitch(checked = plugin.enabled, enabled = actionable, onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggle(it)
                })
            }
            val description = custom?.description?.takeIf { it.isNotBlank() } ?: pluginDescription(plugin)
            if (more && description.isNotBlank()) {
                Spacer(Modifier.height(FolkDimens.Size12))
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = DisplaySettings.moduleDescriptionLines, overflow = TextOverflow.Ellipsis)
            }
            if (more && plugin.depends.isNotEmpty()) {
                Spacer(Modifier.height(FolkDimens.Size8))
                Text("${stringResource(R.string.plugin_dependencies)}: ${plugin.depends.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            plugin.error?.let {
                Spacer(Modifier.height(FolkDimens.Size8))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(FolkDimens.Size12))
            AnimatedVisibility(
                visible = !fold || expanded,
                enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) + expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
                exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
            ) {
                val runLabel = plugin.quickAction?.let { quickActionLabel(it) }?.takeIf { it.isNotBlank() } ?: stringResource(R.string.plugin_action)
                val configLabel = stringResource(R.string.plugin_config)
                val logLabel = stringResource(R.string.plugin_log_title)
                val uninstallLabel = stringResource(R.string.plugin_uninstall)
                AdaptiveModuleButtonRow(
                    buttons = buildList {
                        if (plugin.config.isNotEmpty()) add(ModuleButtonConfig(Icons.Outlined.Tune, configLabel, configLabel, onConfig, actionable))
                        if (plugin.quickAction != null || "action" in plugin.callbacks) add(ModuleButtonConfig(Icons.Outlined.PlayArrow, runLabel, runLabel, onRun, actionable))
                        add(ModuleButtonConfig(Icons.Outlined.Description, logLabel, logLabel, onViewLog, actionable))
                    },
                    trailingButton = ModuleButtonConfig(Icons.Outlined.Delete, uninstallLabel, uninstallLabel, onRemove, actionable,
                        ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)),
                    simpleListBottomBar = iconOnly,
                    spacing = if (iconOnly) 12 else 8,
                )
            }
        }
    }
}

@Composable
fun EmptyPlugins(title: Int, modifier: Modifier = Modifier) {
    FolkStateView(title = stringResource(title), modifier = modifier, icon = Icons.Outlined.Widgets)
}

@Composable
fun ApdNotInstalled() {
    FolkStateView(title = stringResource(R.string.plugin_summary_title), icon = Icons.Outlined.Extension, hint = stringResource(R.string.plugin_summary_not_installed))
}

@Composable
fun configFieldLabel(field: PluginViewModel.PluginConfigField): String =
    pickLocalizedString(field.labels, LocalConfiguration.current.locales[0]) ?: field.label

@Composable
fun quickActionLabel(action: PluginViewModel.PluginQuickAction): String =
    pickLocalizedString(action.labels, LocalConfiguration.current.locales[0]) ?: action.label

@Composable
fun pluginDescription(plugin: PluginViewModel.PluginInfo): String =
    pickLocalizedString(plugin.descriptions, LocalConfiguration.current.locales[0]) ?: plugin.description

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PluginConfigSheet(model: PluginViewModel) {
    val plugin = model.configPlugin ?: return
    val enabled = !model.isLoadingConfig && plugin.id !in model.pending
    ModalBottomSheet(
        onDismissRequest = { if (plugin.id !in model.pending) model.dismissConfig() },
        sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(start = FolkDimens.Size24, end = FolkDimens.Size24, bottom = FolkDimens.Size24), verticalArrangement = Arrangement.spacedBy(FolkDimens.Size12)) {
            Text(plugin.name, style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.plugin_config), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = FolkDimens.Size500 + FolkDimens.Size20).verticalScroll(rememberScrollState())) {
                SegmentedColumn(modifier = Modifier.fillMaxWidth(), horizontalPadding = FolkDimens.Size0) {
                    plugin.config.forEach { field -> item(key = field.key) {
                        PluginConfigRow(field, model.configValues[field.key] ?: field.default.orEmpty(), enabled,
                            { model.changeConfig(field.key, it) }, { model.resetConfig(field.key) })
                    } }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                FolkTextButton(enabled = plugin.id !in model.pending, onClick = model::dismissConfig) { Text(stringResource(android.R.string.cancel)) }
                FolkFilledTonalButton(enabled = enabled && (model.configValues != model.savedConfigValues || model.configDeleted.isNotEmpty()), onClick = model::saveConfig) { Text(stringResource(R.string.plugin_save)) }
            }
        }
    }
}

@Composable
private fun PluginConfigRow(field: PluginViewModel.PluginConfigField, value: String, enabled: Boolean, onChange: (String) -> Unit, onReset: () -> Unit) {
    val title = configFieldLabel(field)
    when {
        field.type.equals("bool", true) -> SegmentedSwitchItem(title = title, summary = field.key.takeIf { it != title }, checked = value.equals("true", true), enabled = enabled, onCheckedChange = { onChange(it.toString()) })
        field.options.isNotEmpty() -> SegmentedChoiceMenu(
            title = title,
            summary = field.key.takeIf { it != title },
            choices = field.options.distinct().map { it to it },
            selected = value,
            valueLabel = value.ifEmpty { stringResource(R.string.plugin_config_unset) },
            enabled = enabled,
            onSelect = onChange,
        )
        else -> Row(Modifier.fillMaxWidth().padding(start = FolkDimens.Size16, end = FolkDimens.Size6, top = FolkDimens.Size6, bottom = FolkDimens.Size2), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextField(value = value, onValueChange = onChange, enabled = enabled, singleLine = true, modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge,
                    placeholder = { Text(stringResource(R.string.plugin_config_unset)) },
                    keyboardOptions = KeyboardOptions(keyboardType = if (field.type.equals("number", true)) KeyboardType.Number else KeyboardType.Text),
                    colors = TextFieldDefaults.colors(focusedContainerColor = FolkColors.Transparent, unfocusedContainerColor = FolkColors.Transparent, disabledContainerColor = FolkColors.Transparent, focusedIndicatorColor = FolkColors.Transparent, unfocusedIndicatorColor = FolkColors.Transparent, disabledIndicatorColor = FolkColors.Transparent))
            }
            if (field.default != null && value != field.default) IconButton(enabled = enabled, modifier = Modifier.size(FolkDimens.Size36), onClick = onReset) { Icon(Icons.Outlined.RestartAlt, stringResource(R.string.plugin_config_reset), modifier = Modifier.size(FolkDimens.Size18)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PluginLogSheet(model: PluginViewModel) {
    val plugin = model.logPlugin ?: return
    ModalBottomSheet(onDismissRequest = model::dismissLog, sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)), containerColor = MaterialTheme.colorScheme.surfaceContainerLow, contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = FolkDimens.Size24, end = FolkDimens.Size24, bottom = FolkDimens.Size24), verticalArrangement = Arrangement.spacedBy(FolkDimens.Size12)) {
            Text(plugin.name, style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.plugin_log_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(model.logText.ifBlank { stringResource(R.string.plugin_log_empty) }, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth().heightIn(max = FolkDimens.Size500 + FolkDimens.Size20).verticalScroll(rememberScrollState()))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { TextButton(onClick = model::dismissLog) { Text(stringResource(R.string.close)) } }
        }
    }
}

@Composable
fun PluginUninstallDialog(model: PluginViewModel) {
    val plugin = model.confirmUninstall ?: return
    FolkDialogSurface(onDismissRequest = { model.confirmUninstall = null }) {
        Column(Modifier.padding(FolkDimens.Size24), verticalArrangement = Arrangement.spacedBy(FolkDimens.Size16)) {
            Text(stringResource(R.string.plugin_uninstall), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.plugin_uninstall_confirm, plugin.name))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                FolkTextButton(onClick = { model.confirmUninstall = null }) { Text(stringResource(android.R.string.cancel)) }
                FolkTextButton(onClick = model::uninstall, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.plugin_uninstall)) }
            }
        }
    }
}
