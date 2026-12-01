package me.bmax.apatch.ui.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.runtime.Composable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.R

/**
 * Common controls for a wallpaper that can use separate light/dark dim and
 * opacity values.
 */
@Composable
fun DualBackgroundSettings(
    dualDimEnabled: Boolean,
    onDualDimEnabledChange: (Boolean) -> Unit,
    dim: Float,
    onDimChange: (Float) -> Unit,
    dayDim: Float,
    onDayDimChange: (Float) -> Unit,
    nightDim: Float,
    onNightDimChange: (Float) -> Unit,
    dualOpacityEnabled: Boolean,
    onDualOpacityEnabledChange: (Boolean) -> Unit,
    opacity: Float,
    onOpacityChange: (Float) -> Unit,
    dayOpacity: Float,
    onDayOpacityChange: (Float) -> Unit,
    nightOpacity: Float,
    onNightOpacityChange: (Float) -> Unit,
    save: () -> Unit,
    dualDimTitle: String = stringResource(R.string.settings_custom_background_dual_dim),
    dualDimDescription: String = stringResource(R.string.settings_custom_background_dual_dim_desc),
    opacityTitle: String = stringResource(R.string.settings_custom_background_opacity),
    dayDimTitle: String = stringResource(R.string.settings_custom_background_day_dim),
    nightDimTitle: String = stringResource(R.string.settings_custom_background_night_dim),
    dualOpacityTitle: String = stringResource(R.string.settings_grid_working_card_dual_opacity),
    dualOpacityDescription: String = stringResource(R.string.settings_grid_working_card_dual_opacity_desc),
    dayOpacityTitle: String = stringResource(R.string.settings_grid_working_card_day_opacity),
    nightOpacityTitle: String = stringResource(R.string.settings_grid_working_card_night_opacity),
    showDualDim: Boolean = true,
) {
    if (showDualDim) {
        SegmentedSwitchItem(
            icon = Icons.Outlined.Contrast,
            title = dualDimTitle,
            summary = dualDimDescription,
            checked = dualDimEnabled,
            onCheckedChange = { onDualDimEnabledChange(it); save() },
        )
    }
    SegmentedSwitchItem(
        icon = Icons.Outlined.Contrast,
        title = dualOpacityTitle,
        summary = dualOpacityDescription,
        checked = dualOpacityEnabled,
        onCheckedChange = { onDualOpacityEnabledChange(it); save() },
    )
    val enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec())
    val exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
    val steps = if (SliderStyleConfig.isDiscrete) 19 else 0
    AnimatedVisibility(dualOpacityEnabled, enter = enter, exit = exit) {
        Column {
            SegmentedSliderItem(title = dayOpacityTitle, value = dayOpacity, steps = steps, onValueChange = onDayOpacityChange, onValueChangeFinished = save)
            SegmentedSliderItem(title = nightOpacityTitle, value = nightOpacity, steps = steps, onValueChange = onNightOpacityChange, onValueChangeFinished = save)
        }
    }
    AnimatedVisibility(!dualOpacityEnabled, enter = enter, exit = exit) {
        SegmentedSliderItem(title = opacityTitle, value = opacity, steps = steps, onValueChange = onOpacityChange, onValueChangeFinished = save)
    }

    AnimatedVisibility(showDualDim && dualDimEnabled, enter = enter, exit = exit) {
        Column {
            SegmentedSliderItem(title = dayDimTitle, value = dayDim, steps = steps, onValueChange = onDayDimChange, onValueChangeFinished = save)
            SegmentedSliderItem(title = nightDimTitle, value = nightDim, steps = steps, onValueChange = onNightDimChange, onValueChangeFinished = save)
        }
    }
    AnimatedVisibility(!showDualDim || !dualDimEnabled, enter = enter, exit = exit) {
        SegmentedSliderItem(title = stringResource(R.string.settings_custom_background_dim), value = dim, steps = steps, onValueChange = onDimChange, onValueChangeFinished = save)
    }
}
