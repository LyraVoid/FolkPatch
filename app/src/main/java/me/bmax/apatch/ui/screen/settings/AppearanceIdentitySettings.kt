package me.bmax.apatch.ui.screen.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedColumnScope
import me.bmax.apatch.ui.component.SegmentedValueItem
import me.bmax.apatch.ui.component.SegmentedNavigationItem
import me.bmax.apatch.ui.screen.settings.general.DpiChooseDialog
import me.bmax.apatch.ui.component.SegmentedChoiceMenu
import me.bmax.apatch.util.DPIUtils
import me.bmax.apatch.util.LauncherIconUtils

internal fun SegmentedColumnScope.appearanceEntryItems(onOpenSection: (String) -> Unit) {
    item(key = "theme") {
        SegmentedNavigationItem(
            icon = Icons.Filled.Palette,
            title = stringResource(R.string.settings_appearance_theme),
            summary = stringResource(R.string.settings_appearance_theme_summary),
            onClick = { onOpenSection("theme") },
        )
    }
    item(key = "wallpaper") {
        SegmentedNavigationItem(
            icon = Icons.Filled.Wallpaper,
            title = stringResource(R.string.settings_appearance_background),
            summary = stringResource(R.string.settings_appearance_background_summary),
            onClick = { onOpenSection("wallpaper") },
        )
    }
    item(key = "font") {
        SegmentedNavigationItem(
            icon = Icons.Filled.FontDownload,
            title = stringResource(R.string.settings_appearance_font),
            summary = stringResource(R.string.settings_appearance_font_summary),
            onClick = { onOpenSection("font") },
        )
    }
}

internal fun SegmentedColumnScope.launcherIconItem() {
    item(key = "general_alt_icon") {
        val context = LocalContext.current
        val prefs = APApplication.sharedPreferences
        var style by remember {
            mutableStateOf(prefs.getString(LauncherIconUtils.PREF_ICON_STYLE, null)
                ?: if (prefs.getBoolean("use_alt_icon", false)) LauncherIconUtils.ICON_STYLE_APATCH
                else LauncherIconUtils.ICON_STYLE_ANIME)
        }
        SegmentedChoiceMenu(
            icon = Icons.Filled.Apps,
            title = stringResource(R.string.settings_launcher_icon),
            choices = listOf(
                LauncherIconUtils.ICON_STYLE_ANIME to stringResource(R.string.launcher_icon_style_anime),
                LauncherIconUtils.ICON_STYLE_GEOMETRY to stringResource(R.string.launcher_icon_style_geometry),
                LauncherIconUtils.ICON_STYLE_APATCH to stringResource(R.string.launcher_icon_style_apatch),
            ),
            selected = style,
            onSelect = {
                LauncherIconUtils.setStyle(context, it)
                style = it
            },
        )
    }
}

@Composable
internal fun DisplayDensitySetting(flat: Boolean, highlightKey: String?) {
    val showDialog = remember { mutableStateOf(false) }
    val dpi = DPIUtils.currentDpi
    SegmentedColumn(flat = flat, highlightKey = highlightKey) {
        item(key = "general_dpi") {
            SegmentedValueItem(
                icon = Icons.Filled.FormatSize,
                title = stringResource(R.string.settings_app_dpi),
                value = if (dpi == DPIUtils.DEFAULT_DPI) stringResource(R.string.system_default)
                else "${DPIUtils.getDpiFriendlyName(dpi)} ($dpi DPI)",
                onClick = { showDialog.value = true },
            )
        }
    }
    if (showDialog.value) DpiChooseDialog(showDialog)
}
