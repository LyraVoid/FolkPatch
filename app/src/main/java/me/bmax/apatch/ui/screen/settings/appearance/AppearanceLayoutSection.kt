package me.bmax.apatch.ui.screen.settings.appearance

import androidx.compose.material.icons.automirrored.rounded.LabelOff
import androidx.compose.material.icons.automirrored.filled.ViewList
import android.content.ActivityNotFoundException
import android.net.Uri
import me.bmax.apatch.util.ui.showToast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import kotlinx.coroutines.launch
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.rememberConfirmDialog
import me.bmax.apatch.ui.component.LoadingDialogHandle
import me.bmax.apatch.ui.theme.BackgroundConfig
import me.bmax.apatch.ui.theme.BackgroundManager
import me.bmax.apatch.ui.theme.refreshTheme
import me.bmax.apatch.util.PermissionUtils
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedSliderItem
import me.bmax.apatch.ui.component.SegmentedSwitchItem
import me.bmax.apatch.ui.component.SegmentedValueItem
import me.bmax.apatch.ui.component.SegmentedChoiceMenu
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.SwapHoriz
import me.bmax.apatch.ui.LayoutVariant
import androidx.compose.material3.*
import androidx.compose.runtime.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceLayoutSection(
    flat: Boolean,
    highlightKey: String?,
    snackBarHost: SnackbarHostState,
    loadingDialog: LoadingDialogHandle,
    currentStyle: String?,
    isStatsLayout: Boolean,
    statsTopLayout: String,
    onStatsTopLayoutSelected: (String) -> Unit,
    isListStyle: Boolean,
    isDefaultStyle: Boolean,
    currentBadgeTextMode: String,
    showCustomBadgeTextDialog: MutableState<Boolean>,
    onHomeLayoutSelected: (String) -> Unit,
) {
    val prefs = APApplication.sharedPreferences
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var layoutVariant by remember {
        mutableStateOf(LayoutVariant.fromValue(prefs.getString("layout_variant", LayoutVariant.M3E)))
    }

    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { preferences, key ->
            if (key == "layout_variant") {
                layoutVariant = LayoutVariant.fromValue(
                    preferences.getString("layout_variant", LayoutVariant.M3E)
                )
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

        val pickTitleImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                loadingDialog.show()
                val success = BackgroundManager.saveAndApplyTitleImage(context, it)
                loadingDialog.hide()
                if (success) {
                    snackBarHost.showSnackbar(message = context.getString(R.string.settings_title_image_saved))
                    refreshTheme.value = true
                } else {
                    snackBarHost.showSnackbar(message = context.getString(R.string.settings_title_image_error))
                }
            }
        }
    }

    SegmentedColumn(title = stringResource(R.string.settings_appearance_layout), flat = flat, highlightKey = highlightKey) {
        item(key = "appearance_home_layout") {
            val choices = listOf(
                "default" to stringResource(R.string.settings_home_layout_default),
                "kernelsu" to stringResource(R.string.settings_home_layout_grid),
                "focus" to stringResource(R.string.settings_home_layout_focus),
                "circle" to stringResource(R.string.settings_home_layout_circle),
                "dashboard_ui" to stringResource(R.string.settings_home_layout_dashboard_pro),
                "stats" to stringResource(R.string.settings_home_layout_stats),
            )
            SegmentedChoiceMenu(
                icon = Icons.Filled.GridView,
                title = stringResource(R.string.settings_home_layout_style),
                choices = choices,
                selected = currentStyle?.takeIf { style -> choices.any { it.first == style } } ?: "default",
                onSelect = onHomeLayoutSelected,
            )
        }

        item(key = "appearance_stats_top_layout", visible = isStatsLayout) {
            SegmentedChoiceMenu(
                icon = Icons.Rounded.SpaceDashboard,
                title = stringResource(R.string.settings_stats_top_layout),
                choices = listOf(
                    "list" to stringResource(R.string.settings_stats_top_layout_list),
                    "grid" to stringResource(R.string.settings_stats_top_layout_grid),
                ),
                selected = statsTopLayout,
                onSelect = onStatsTopLayoutSelected,
            )
        }

        item(key = "appearance_layout_variant") {
            SegmentedChoiceMenu(
                icon = Icons.Rounded.SpaceDashboard,
                title = stringResource(R.string.settings_layout_variant),
                summary = stringResource(R.string.settings_layout_variant_summary),
                choices = LayoutVariant.supported.map { variant ->
                    variant to stringResource(
                        if (variant == LayoutVariant.TRADITIONAL) R.string.settings_layout_variant_traditional
                        else R.string.settings_layout_variant_m3e,
                    )
                },
                selected = layoutVariant,
                onSelect = { variant -> prefs.edit { putString("layout_variant", variant) } },
            )
        }

        item(key = "appearance_list_card_badge", visible = isListStyle) {
            SegmentedSwitchItem(
                icon = Icons.AutoMirrored.Rounded.LabelOff,
                title = stringResource(id = R.string.settings_list_card_hide_status_badge),
                summary = stringResource(id = R.string.settings_list_card_hide_status_badge_summary),
                checked = BackgroundConfig.isListWorkingCardModeHidden,
                onCheckedChange = {
                    BackgroundConfig.setListWorkingCardModeHiddenState(it)
                    BackgroundConfig.save(context)
                },
            )
        }

        item(key = "appearance_custom_badge_text_list", visible = isListStyle && !BackgroundConfig.isListWorkingCardModeHidden) {
            SegmentedValueItem(
            icon = Icons.Filled.Badge,
            title = stringResource(id = R.string.settings_custom_badge_text),
            summary = currentBadgeTextMode,
            onClick = { showCustomBadgeTextDialog.value = true },
        )
        }

        item(key = "appearance_list_info_icons", visible = isDefaultStyle) {
            var showListInfoIcons by remember { mutableStateOf(prefs.getBoolean("list_info_show_icons", false)) }
            SegmentedSwitchItem(
                icon = Icons.AutoMirrored.Filled.ViewList,
                title = stringResource(id = R.string.settings_list_info_show_icons),
                summary = stringResource(id = R.string.settings_list_info_show_icons_summary),
                checked = showListInfoIcons,
                onCheckedChange = {
                    showListInfoIcons = it
                    prefs.edit().putBoolean("list_info_show_icons", it).apply()
                    refreshTheme.value = true
                },
            )
        }

        item(key = "appearance_advanced_title") {
            SegmentedSwitchItem(
                icon = Icons.Rounded.Image,
                title = stringResource(id = R.string.settings_advanced_title_style),
                summary = if (BackgroundConfig.isAdvancedTitleStyleEnabled) stringResource(id = R.string.settings_advanced_title_style_enabled) else stringResource(id = R.string.settings_advanced_title_style_summary),
                checked = BackgroundConfig.isAdvancedTitleStyleEnabled,
                onCheckedChange = {
                    BackgroundConfig.setAdvancedTitleStyleEnabledState(it)
                    BackgroundConfig.save(context)
                    refreshTheme.value = true
                },
            )
        }

        item(key = "appearance_select_title_image", visible = { BackgroundConfig.isAdvancedTitleStyleEnabled }) {
            SegmentedValueItem(
                icon = Icons.Rounded.FileOpen,
                title = stringResource(R.string.settings_select_title_image),
                summary = if (BackgroundConfig.titleImageUri != null) stringResource(R.string.settings_title_image_selected) else null,
                onClick = {
                    if (PermissionUtils.hasExternalStoragePermission(context)) {
                        try {
                            pickTitleImageLauncher.launch("image/*")
                        } catch (e: ActivityNotFoundException) {
                            showToast(context, e.message ?: "")
                        }
                    } else {
                        showToast(context, context.getString(R.string.settings_title_image_permission_required))
                    }
                },
            )
        }

        group(visible = { BackgroundConfig.isAdvancedTitleStyleEnabled }) {
            item(key = "appearance_title_day_opacity") {
                SegmentedSliderItem(
                    icon = Icons.Rounded.LightMode,
                    title = stringResource(id = R.string.settings_title_image_day_opacity),
                    value = BackgroundConfig.titleImageDayOpacity,
                    onValueChange = { BackgroundConfig.setTitleImageDayOpacityValue(it) },
                    onValueChangeFinished = { BackgroundConfig.save(context) },
                )
            }

            item(key = "appearance_title_night_opacity") {
                SegmentedSliderItem(
                    icon = Icons.Rounded.DarkMode,
                    title = stringResource(id = R.string.settings_title_image_night_opacity),
                    value = BackgroundConfig.titleImageNightOpacity,
                    onValueChange = { BackgroundConfig.setTitleImageNightOpacityValue(it) },
                    onValueChangeFinished = { BackgroundConfig.save(context) },
                )
            }

            item(key = "appearance_title_image_dim") {
                SegmentedSliderItem(
                    icon = Icons.Rounded.Contrast,
                    title = stringResource(id = R.string.settings_title_image_dim),
                    value = BackgroundConfig.titleImageDim,
                    onValueChange = { BackgroundConfig.setTitleImageDimValue(it) },
                    onValueChangeFinished = { BackgroundConfig.save(context) },
                )
            }

            item(key = "appearance_title_image_offset_x") {
                SegmentedSliderItem(
                    icon = Icons.Rounded.SwapHoriz,
                    title = stringResource(id = R.string.settings_title_image_offset_x),
                    value = BackgroundConfig.titleImageOffsetX,
                    valueRange = -2f..2f,
                    valueFormat = { "${(it * 100).toInt()} dp" },
                    onValueChange = { BackgroundConfig.setTitleImageOffsetXValue(it) },
                    onValueChangeFinished = { BackgroundConfig.save(context) },
                )
            }
        }

        item(key = "appearance_clear_title_image", visible = { BackgroundConfig.isAdvancedTitleStyleEnabled && !BackgroundConfig.titleImageUri.isNullOrEmpty() }) {
            val clearTitleImageDialog = rememberConfirmDialog(
                onConfirm = {
                    scope.launch {
                        loadingDialog.show()
                        BackgroundManager.clearTitleImage(context)
                        loadingDialog.hide()
                        snackBarHost.showSnackbar(message = context.getString(R.string.settings_title_image_cleared))
                        refreshTheme.value = true
                    }
                },
            )
            SegmentedValueItem(
                icon = Icons.Filled.Delete,
                title = stringResource(R.string.settings_clear_title_image),
                onClick = {
                    clearTitleImageDialog.showConfirm(
                        title = context.getString(R.string.settings_clear_title_image),
                        content = context.getString(R.string.settings_clear_title_image_confirm),
                        markdown = false,
                    )
                },
            )
        }
    }
}
