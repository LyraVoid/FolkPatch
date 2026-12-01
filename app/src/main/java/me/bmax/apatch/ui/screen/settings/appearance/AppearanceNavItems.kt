package me.bmax.apatch.ui.screen.settings.appearance

import me.bmax.apatch.ui.theme.tokens.FolkDimens
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.Icons
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import me.bmax.apatch.R
import me.bmax.apatch.ui.theme.BackgroundConfig
import me.bmax.apatch.util.ui.FloatingBarConfig
import androidx.compose.ui.draw.rotate
import me.bmax.apatch.ui.component.folk.FolkSettingsDimens
import me.bmax.apatch.ui.component.SegmentedSliderItem
import me.bmax.apatch.ui.component.SegmentedSwitchItem
import me.bmax.apatch.ui.component.SegmentedPreferenceItem
import me.bmax.apatch.ui.component.SegmentedCheckboxItem
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import android.content.Context
import android.content.SharedPreferences
import me.bmax.apatch.ui.component.SegmentedColumnScope
import me.bmax.apatch.ui.component.SegmentedChoiceMenu

fun SegmentedColumnScope.appearanceNavItems(
    kPatchReady: Boolean,
    isFloatingNav: Boolean,
    context: Context,
    prefs: SharedPreferences,
    showNavApm: Boolean,
    onShowNavApmChange: (Boolean) -> Unit,
    showNavKpm: Boolean,
    onShowNavKpmChange: (Boolean) -> Unit,
    showNavSuperUser: Boolean,
    onShowNavSuperUserChange: (Boolean) -> Unit,
    navMode: String,
    onNavModeSelected: (String) -> Unit,
    floatingAutoHide: Boolean,
    onFloatingAutoHideChange: (Boolean) -> Unit,
    floatingSwipeHide: Boolean,
    onFloatingSwipeHideChange: (Boolean) -> Unit,
    navLayoutExpanded: androidx.compose.runtime.State<Boolean>,
    onNavLayoutExpandedChange: () -> Unit,
) {
    group(visible = { kPatchReady }) {
        item(key = "appearance_nav_layout") {
            val rotationState by animateFloatAsState(
                targetValue = if (navLayoutExpanded.value) 180f else 0f,
                label = "ArrowRotation",
            )
            SegmentedPreferenceItem(
                icon = Icons.Rounded.Navigation,
                title = stringResource(id = R.string.settings_nav_layout_title),
                summary = stringResource(id = R.string.settings_nav_layout_summary),
                onClick = onNavLayoutExpandedChange,
                trailing = {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(FolkSettingsDimens.ChevronSize)
                            .rotate(rotationState),
                    )
                },
            )
        }

        item(key = "appearance_nav_layout_apm", visible = { navLayoutExpanded.value }) {
            SegmentedCheckboxItem(
                icon = Icons.Rounded.Apps,
                title = stringResource(id = R.string.settings_show_apm),
                checked = showNavApm,
                onCheckedChange = {
                    onShowNavApmChange(it)
                    prefs.edit().putBoolean("show_nav_apm", it).apply()
                },
            )
        }
        item(key = "appearance_nav_layout_kpm", visible = { navLayoutExpanded.value }) {
            SegmentedCheckboxItem(
                icon = Icons.Rounded.Memory,
                title = stringResource(id = R.string.settings_show_kpm),
                checked = showNavKpm,
                onCheckedChange = {
                    onShowNavKpmChange(it)
                    prefs.edit().putBoolean("show_nav_kpm", it).apply()
                },
            )
        }
        item(key = "appearance_nav_layout_superuser", visible = { navLayoutExpanded.value }) {
            SegmentedCheckboxItem(
                icon = Icons.Rounded.AdminPanelSettings,
                title = stringResource(id = R.string.settings_show_superuser),
                checked = showNavSuperUser,
                onCheckedChange = {
                    onShowNavSuperUserChange(it)
                    prefs.edit().putBoolean("show_nav_superuser", it).apply()
                },
            )
        }
    }

    item(key = "appearance_nav_scheme") {
        SegmentedChoiceMenu(
            icon = Icons.Rounded.SpaceDashboard,
            title = stringResource(R.string.settings_nav_scheme),
            summary = stringResource(R.string.settings_nav_mode_summary),
            choices = listOf(
                "auto" to stringResource(R.string.settings_nav_mode_auto),
                "bottom" to stringResource(R.string.settings_nav_mode_bottom),
                "rail" to stringResource(R.string.settings_nav_mode_rail),
                "floating" to stringResource(R.string.settings_nav_mode_floating),
            ),
            selected = navMode,
            onSelect = onNavModeSelected,
        )
    }

    group(visible = { isFloatingNav }) {
        item(key = "appearance_floating_bar_style") {
            var style by remember { mutableStateOf(prefs.getString("floating_bar_style", FloatingBarConfig.DEFAULT_STYLE)) }
            DisposableEffect(prefs) {
                val listener = SharedPreferences.OnSharedPreferenceChangeListener { preferences, key ->
                    if (key == "floating_bar_style") style = preferences.getString(key, FloatingBarConfig.DEFAULT_STYLE)
                }
                prefs.registerOnSharedPreferenceChangeListener(listener)
                onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
            }
            SegmentedChoiceMenu(
                icon = Icons.Rounded.Style,
                title = stringResource(R.string.settings_floating_bar_style),
                choices = listOf(
                    FloatingBarConfig.STYLE_STANDARD to stringResource(R.string.settings_bottom_bar_standard),
                    FloatingBarConfig.STYLE_DRAWER to stringResource(R.string.settings_bottom_bar_drawer),
                ),
                selected = style,
                onSelect = { prefs.edit { putString("floating_bar_style", it) } },
            )
        }
        item(key = "appearance_navbar_glass") {
            SegmentedSwitchItem(
                icon = Icons.Rounded.BlurOn,
                title = stringResource(id = R.string.settings_navbar_glass_effect),
                summary = stringResource(id = R.string.settings_navbar_glass_effect_summary),
                checked = BackgroundConfig.isNavBarGlassEnabled,
                onCheckedChange = {
                    BackgroundConfig.setNavBarGlassEnabledState(it)
                    BackgroundConfig.save(context)
                },
            )
        }

        item(key = "appearance_navbar_glass_blur", visible = { BackgroundConfig.isNavBarGlassEnabled }) {
            SegmentedSliderItem(
                title = stringResource(id = R.string.settings_navbar_glass_blur_strength),
                value = BackgroundConfig.navBarGlassBlurStrength,
                onValueChange = { BackgroundConfig.setNavBarGlassBlurStrengthValue(it) },
                onValueChangeFinished = { BackgroundConfig.save(context) },
            )
        }

        item(key = "appearance_navbar_glass_transparency", visible = { BackgroundConfig.isNavBarGlassEnabled }) {
            SegmentedSliderItem(
                title = stringResource(id = R.string.settings_navbar_glass_transparency),
                value = BackgroundConfig.navBarGlassTransparency,
                onValueChange = { BackgroundConfig.setNavBarGlassTransparencyValue(it) },
                onValueChangeFinished = { BackgroundConfig.save(context) },
            )
        }

        item(key = "appearance_navbar_glass_highlight", visible = { BackgroundConfig.isNavBarGlassEnabled }) {
            SegmentedSliderItem(
                title = stringResource(id = R.string.settings_navbar_glass_highlight_strength),
                value = BackgroundConfig.navBarGlassHighlightStrength,
                onValueChange = { BackgroundConfig.setNavBarGlassHighlightStrengthValue(it) },
                onValueChangeFinished = { BackgroundConfig.save(context) },
            )
        }

        item(key = "appearance_navbar_glass_specular", visible = { BackgroundConfig.isNavBarGlassEnabled }) {
            SegmentedSwitchItem(
                icon = Icons.Rounded.LensBlur,
                title = stringResource(id = R.string.settings_navbar_glass_specular),
                summary = stringResource(id = R.string.settings_navbar_glass_specular_summary),
                checked = BackgroundConfig.isNavBarGlassSpecularEnabled,
                onCheckedChange = {
                    BackgroundConfig.setNavBarGlassSpecularEnabledState(it)
                    BackgroundConfig.save(context)
                },
            )
        }

        item(key = "appearance_navbar_glass_glow", visible = { BackgroundConfig.isNavBarGlassEnabled }) {
            SegmentedSwitchItem(
                icon = Icons.Rounded.Grain,
                title = stringResource(id = R.string.settings_navbar_glass_inner_glow),
                summary = stringResource(id = R.string.settings_navbar_glass_inner_glow_summary),
                checked = BackgroundConfig.isNavBarGlassInnerGlowEnabled,
                onCheckedChange = {
                    BackgroundConfig.setNavBarGlassInnerGlowEnabledState(it)
                    BackgroundConfig.save(context)
                },
            )
        }

        item(key = "appearance_navbar_glass_border", visible = { BackgroundConfig.isNavBarGlassEnabled }) {
            SegmentedSwitchItem(
                icon = Icons.Rounded.BorderStyle,
                title = stringResource(id = R.string.settings_navbar_glass_border),
                summary = stringResource(id = R.string.settings_navbar_glass_border_summary),
                checked = BackgroundConfig.isNavBarGlassBorderEnabled,
                onCheckedChange = {
                    BackgroundConfig.setNavBarGlassBorderEnabledState(it)
                    BackgroundConfig.save(context)
                },
            )
        }

        // ---- 紧凑圆角风格 ----
        // 仅非毛玻璃模式显示（毛玻璃已有独立的外观控制）
        item(key = "appearance_compact_rounded_bar", visible = { !BackgroundConfig.isNavBarGlassEnabled }) {
            SegmentedSwitchItem(
                icon = Icons.Rounded.RoundedCorner,
                title = stringResource(id = R.string.settings_compact_rounded_bar),
                summary = stringResource(id = R.string.settings_compact_rounded_bar_summary),
                checked = FloatingBarConfig.isCompactRoundedStyle,
                onCheckedChange = { enabled ->
                    FloatingBarConfig.isCompactRoundedStyle = enabled
                    FloatingBarConfig.save(context)
                },
            )
        }

        item(key = "appearance_floating_auto_hide") {
            SegmentedSwitchItem(
                icon = Icons.Rounded.VisibilityOff,
                title = stringResource(id = R.string.settings_floating_auto_hide),
                summary = stringResource(id = R.string.settings_floating_auto_hide_summary),
                checked = floatingAutoHide,
                onCheckedChange = {
                    onFloatingAutoHideChange(it)
                    prefs.edit().putBoolean("floating_auto_hide", it).apply()
                },
            )
        }

        item(key = "appearance_floating_swipe_hide") {
            SegmentedSwitchItem(
                icon = Icons.Rounded.Swipe,
                title = stringResource(id = R.string.settings_floating_swipe_hide),
                summary = stringResource(id = R.string.settings_floating_swipe_hide_summary),
                checked = floatingSwipeHide,
                onCheckedChange = {
                    onFloatingSwipeHideChange(it)
                    prefs.edit().putBoolean("floating_swipe_hide", it).apply()
                },
            )
        }
    }
}
