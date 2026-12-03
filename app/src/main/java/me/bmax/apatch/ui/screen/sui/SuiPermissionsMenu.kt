@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package me.bmax.apatch.ui.screen.sui

import me.bmax.apatch.ui.component.folk.FolkIconButton

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CheckableDropdownMenuItem
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuItemShapes
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.R
import me.bmax.apatch.sui.SuiAdbRootMode
import me.bmax.apatch.sui.SuiMode
import me.bmax.apatch.ui.viewmodel.SuiPermissionsUiState

/** The overflow menu holds Sui's own settings; the two choosers open as pages you can leave again. */
private enum class SuiMenuPage { MAIN, DEFAULT_PERMISSION, ADB_ROOT }

private const val MAIN_MENU_ITEM_COUNT = 5

@Composable
internal fun SuiPermissionsMenu(uiState: SuiPermissionsUiState, actions: SuiPermissionsActions) {
    val haptic = LocalHapticFeedback.current
    var showMenu by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf(SuiMenuPage.MAIN) }

    Box {
        FolkIconButton(
            onClick = {
                page = SuiMenuPage.MAIN
                showMenu = true
            },
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.sui_permissions_filter),
            )
        }

        DropdownMenuPopup(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
        ) {
            val hapticNow = {
                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
            }
            when (page) {
                SuiMenuPage.MAIN -> SuiMainMenu(
                    uiState = uiState,
                    actions = actions,
                    haptic = hapticNow,
                    onOpen = { page = it },
                    onClose = { showMenu = false },
                )

                SuiMenuPage.DEFAULT_PERMISSION -> SuiChoiceMenu(
                    titleRes = R.string.sui_batch_unconfigured,
                    selectedFlags = uiState.defaultMode.flags,
                    choices = listOf(
                        R.string.sui_mode_root to SuiMode.ROOT.flags,
                        R.string.sui_mode_shell to SuiMode.SHELL.flags,
                        R.string.sui_mode_deny to SuiMode.DENY.flags,
                        R.string.sui_mode_hide to SuiMode.HIDDEN.flags,
                        R.string.sui_mode_ask to SuiMode.DEFAULT.flags,
                    ),
                    onBack = { page = SuiMenuPage.MAIN },
                    onSelect = {
                        actions.onSetDefaultMode(SuiMode.of(it))
                        showMenu = false
                    },
                )

                SuiMenuPage.ADB_ROOT -> SuiChoiceMenu(
                    titleRes = R.string.sui_adb_root,
                    selectedFlags = uiState.adbRootMode.flags,
                    choices = listOf(
                        R.string.sui_adb_root_off to SuiAdbRootMode.OFF.flags,
                        R.string.sui_adb_root_once to SuiAdbRootMode.ONCE.flags,
                        R.string.sui_adb_root_always to SuiAdbRootMode.ALWAYS.flags,
                    ),
                    onBack = { page = SuiMenuPage.MAIN },
                    onSelect = {
                        actions.onSetAdbRootMode(SuiAdbRootMode.of(it))
                        showMenu = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SuiMainMenu(
    uiState: SuiPermissionsUiState,
    actions: SuiPermissionsActions,
    haptic: () -> Unit,
    onOpen: (SuiMenuPage) -> Unit,
    onClose: () -> Unit,
) {
    DropdownMenuGroup(shapes = MenuDefaults.groupShapes()) {
        CheckableDropdownMenuItem(
            text = { Text(stringResource(R.string.sui_filter_shizuku_apps)) },
            checked = uiState.showOnlyShizukuApps,
            checkedLeadingIcon = { CheckIcon() },
            onCheckedChange = {
                haptic()
                actions.onToggleShowOnlyShizukuApps()
                onClose()
            },
            shapes = MenuDefaults.itemShape(index = 0, count = MAIN_MENU_ITEM_COUNT),
        )
        SuiSubmenuEntry(
            labelRes = R.string.sui_batch_unconfigured,
            shapes = MenuDefaults.itemShape(index = 1, count = MAIN_MENU_ITEM_COUNT),
            onClick = {
                haptic()
                onOpen(SuiMenuPage.DEFAULT_PERMISSION)
            },
        )
        CheckableDropdownMenuItem(
            text = { Text(stringResource(R.string.sui_legacy_compat)) },
            checked = uiState.legacyBinderCompat,
            checkedLeadingIcon = { CheckIcon() },
            onCheckedChange = {
                haptic()
                actions.onToggleLegacyBinderCompat()
                onClose()
            },
            shapes = MenuDefaults.itemShape(index = 2, count = MAIN_MENU_ITEM_COUNT),
        )
        CheckableDropdownMenuItem(
            text = { Text(stringResource(R.string.sui_ksu_no_escape)) },
            checked = uiState.ksuNoEscape,
            checkedLeadingIcon = { CheckIcon() },
            onCheckedChange = {
                haptic()
                actions.onToggleKsuNoEscape()
                onClose()
            },
            shapes = MenuDefaults.itemShape(index = 3, count = MAIN_MENU_ITEM_COUNT),
        )
        SuiSubmenuEntry(
            labelRes = R.string.sui_adb_root,
            shapes = MenuDefaults.itemShape(index = 4, count = MAIN_MENU_ITEM_COUNT),
            onClick = {
                haptic()
                onOpen(SuiMenuPage.ADB_ROOT)
            },
        )
    }
}

/** An entry that leads into another page of the menu, marked with a chevron. */
@Composable
private fun SuiSubmenuEntry(
    @StringRes labelRes: Int,
    shapes: MenuItemShapes,
    onClick: () -> Unit,
) {
    SelectableDropdownMenuItem(
        text = { Text(stringResource(labelRes)) },
        selected = false,
        trailingContent = {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        },
        onClick = onClick,
        shapes = shapes,
    )
}

/** A page of choices, with the way back at the top so the menu is never a dead end. */
@Composable
private fun SuiChoiceMenu(
    @StringRes titleRes: Int,
    selectedFlags: Int,
    choices: List<Pair<Int, Int>>,
    onBack: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    val itemCount = choices.size + 1
    DropdownMenuGroup(shapes = MenuDefaults.groupShapes()) {
        SelectableDropdownMenuItem(
            text = { Text(stringResource(titleRes)) },
            selected = false,
            leadingIcon = {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            },
            onClick = onBack,
            shapes = MenuDefaults.itemShape(index = 0, count = itemCount),
        )
        choices.forEachIndexed { index, (labelRes, flags) ->
            SelectableDropdownMenuItem(
                text = { Text(stringResource(labelRes)) },
                selected = flags == selectedFlags,
                selectedLeadingIcon = { CheckIcon() },
                onClick = { onSelect(flags) },
                shapes = MenuDefaults.itemShape(index = index + 1, count = itemCount),
            )
        }
    }
}

@Composable
private fun CheckIcon() {
    Icon(
        Icons.Filled.Check,
        contentDescription = null,
        modifier = Modifier.size(MenuDefaults.LeadingIconSize),
    )
}
