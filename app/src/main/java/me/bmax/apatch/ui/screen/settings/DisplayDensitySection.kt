package me.bmax.apatch.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SliderStyleConfig
import me.bmax.apatch.ui.component.TonalCard
import me.bmax.apatch.ui.component.folk.FolkSettingsDimens
import me.bmax.apatch.ui.theme.DisplaySettings
import me.bmax.apatch.ui.theme.tokens.FolkDimens
import me.bmax.apatch.ui.theme.tokens.FolkShape
import kotlin.math.roundToInt

@Composable
internal fun DisplayDensitySection(highlightKey: String?) {
    val context = LocalContext.current
    DisplayDensityCard(
        icon = Icons.Filled.AspectRatio,
        title = stringResource(R.string.settings_page_scale),
        summary = stringResource(R.string.settings_page_scale_summary),
        initial = DisplaySettings.pageScale,
        range = DisplaySettings.scaleRange,
        steps = if (SliderStyleConfig.isDiscrete) 14 else 0,
        format = { "${(it * 100).roundToInt()}%" },
        reveal = highlightKey == "general_dpi",
        onCommit = DisplaySettings::savePageScale,
    )
    DisplayDensityCard(
        icon = Icons.Filled.Description,
        title = stringResource(R.string.settings_module_description_max_lines),
        summary = stringResource(R.string.settings_module_description_max_lines_summary),
        initial = DisplaySettings.moduleDescriptionLines.toFloat(),
        range = 1f..5f,
        steps = 3,
        format = { context.getString(R.string.settings_description_line_count, it.roundToInt()) },
        reveal = highlightKey == "appearance_module_description_lines",
        onCommit = { DisplaySettings.saveModuleDescriptionLines(it.roundToInt()) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DisplayDensityCard(
    icon: ImageVector,
    title: String,
    summary: String,
    initial: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    format: (Float) -> String,
    reveal: Boolean,
    onCommit: (Float) -> Unit,
) {
    val value = remember(initial) { mutableFloatStateOf(initial) }
    val sliderState = key(initial, steps) {
        rememberSliderState(value = initial, steps = steps, trackRange = range)
    }
    val requester = remember { BringIntoViewRequester() }
    if (reveal) LaunchedEffect(requester) {
        withFrameNanos { }
        requester.bringIntoView()
    }
    TonalCard(
        modifier = Modifier
            .padding(horizontal = FolkSettingsDimens.ScreenPadding)
            .padding(bottom = FolkDimens.Size12)
            .bringIntoViewRequester(requester),
        flat = true,
        shape = FolkShape.Corner24,
    ) {
        Column(
            Modifier.padding(FolkDimens.Size16),
            verticalArrangement = Arrangement.spacedBy(FolkDimens.Size8),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(FolkDimens.Size12))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(FolkDimens.Size8))
                Text(
                    format(value.floatValue),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Slider(
                state = sliderState,
                onValueChange = { value.floatValue = it },
                onValueChangeFinished = { onCommit(value.floatValue) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
