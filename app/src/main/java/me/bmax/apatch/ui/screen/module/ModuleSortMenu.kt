package me.bmax.apatch.ui.screen.module

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CheckableDropdownMenuItem
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ModuleSortMenu(
    expanded: Boolean,
    groups: Set<ModuleSortGroup>,
    enabledFirst: Boolean,
    nameOrder: ModuleNameOrder,
    customOrder: List<String>,
    customOrderEnabled: Boolean,
    onDismiss: () -> Unit,
    onGroupChange: (ModuleSortGroup, Boolean) -> Unit,
    onEnabledFirstChange: (Boolean) -> Unit,
    onNameOrderChange: (ModuleNameOrder) -> Unit,
    onCustomOrderEnabledChange: (Boolean) -> Unit,
    onResetCustomOrder: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val showReset = customOrderEnabled || customOrder.isNotEmpty()
    val groupColor = MenuDefaults.groupStandardContainerColor.copy(alpha = 1f)

    DropdownMenuPopup(expanded = expanded, onDismissRequest = onDismiss) {
        val priorityCount = 1 + ModuleSortPriorityGroups.size
        DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 0, count = 2), containerColor = groupColor) {
            MenuCheckItem(
                text = stringResource(R.string.module_sort_enabled_first),
                checked = enabledFirst,
                shapeIndex = 0,
                shapeCount = priorityCount,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                onEnabledFirstChange(!enabledFirst)
            }
            ModuleSortPriorityGroups.forEachIndexed { index, group ->
                val checked = group in groups
                MenuCheckItem(
                    text = stringResource(group.titleForMenu()),
                    checked = checked,
                    shapeIndex = index + 1,
                    shapeCount = priorityCount,
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    onGroupChange(group, !checked)
                }
            }
        }

        Spacer(Modifier.height(MenuDefaults.GroupSpacing))

        DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 1, count = 2), containerColor = groupColor) {
            val orderCount = 3 + if (showReset) 1 else 0
            MenuCheckItem(
                text = stringResource(R.string.sort_asc),
                checked = nameOrder == ModuleNameOrder.Ascending,
                shapeIndex = 0,
                shapeCount = orderCount,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                onNameOrderChange(ModuleNameOrder.Ascending)
            }
            MenuCheckItem(
                text = stringResource(R.string.sort_desc),
                checked = nameOrder == ModuleNameOrder.Descending,
                shapeIndex = 1,
                shapeCount = orderCount,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                onNameOrderChange(ModuleNameOrder.Descending)
            }
            MenuCheckItem(
                text = stringResource(R.string.module_sort_custom_order),
                checked = customOrderEnabled,
                shapeIndex = 2,
                shapeCount = orderCount,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                onCustomOrderEnabledChange(!customOrderEnabled)
                onDismiss()
            }
            if (showReset) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.module_sort_reset_custom_order)) },
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                        onResetCustomOrder()
                        onDismiss()
                    },
                    shape = MenuDefaults.itemShape(index = 3, count = orderCount).shape,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MenuCheckItem(
    text: String,
    checked: Boolean,
    shapeIndex: Int,
    shapeCount: Int,
    onClick: () -> Unit,
) {
    CheckableDropdownMenuItem(
        text = { Text(text) },
        checked = checked,
        onCheckedChange = { onClick() },
        shapes = MenuDefaults.itemShape(index = shapeIndex, count = shapeCount),
        checkedLeadingIcon = {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(MenuDefaults.LeadingIconSize))
        },
    )
}

private fun ModuleSortGroup.titleForMenu(): Int = when (this) {
    ModuleSortGroup.MetaModule -> R.string.module_sort_group_metamodule
    ModuleSortGroup.Zygisk -> R.string.module_sort_kind_zygisk
    ModuleSortGroup.LSPosed -> R.string.module_sort_kind_lsposed
    ModuleSortGroup.WebUi -> R.string.module_sort_kind_webui
    ModuleSortGroup.ActionScript -> R.string.module_sort_kind_action
}
