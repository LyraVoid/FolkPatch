package me.bmax.apatch.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import me.bmax.apatch.ui.theme.tokens.LocalFolkWallpaperTokens

data class ModuleButtonConfig(
    val icon: ImageVector,
    val text: String,
    val contentDescription: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val colors: ButtonColors? = null
)

@Composable
fun AdaptiveModuleButtonRow(
    buttons: List<ModuleButtonConfig>,
    trailingButton: ModuleButtonConfig? = null,
    simpleListBottomBar: Boolean,
    spacing: Int = 8,
    opacity: Float = 1f
) {
    if (simpleListBottomBar) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val count = buttons.size + if (trailingButton == null) 0 else 1
            if (maxWidth < (ButtonDefaults.MinWidth + 12.dp) * count) {
                WrappedModuleButtons(buttons, trailingButton, opacity, 12)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    buttons.forEach { ModuleActionButton(it, iconOnly = true, opacity = opacity) }
                    Spacer(Modifier.weight(1f))
                    trailingButton?.let { ModuleActionButton(it, iconOnly = true, opacity = opacity) }
                }
            }
        }
    } else {
        AdaptiveButtonRowLayout(
            buttons = buttons,
            trailingButton = trailingButton,
            spacing = spacing,
            opacity = opacity
        )
    }
}

@Composable
private fun WrappedModuleButtons(
    buttons: List<ModuleButtonConfig>,
    trailingButton: ModuleButtonConfig?,
    opacity: Float,
    spacing: Int,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.dp),
        verticalArrangement = Arrangement.spacedBy(spacing.dp),
    ) {
        buttons.forEach { ModuleActionButton(it, iconOnly = true, opacity = opacity) }
        trailingButton?.let { ModuleActionButton(it, iconOnly = true, opacity = opacity) }
    }
}

@Composable
private fun AdaptiveButtonRowLayout(
    buttons: List<ModuleButtonConfig>,
    trailingButton: ModuleButtonConfig?,
    spacing: Int,
    opacity: Float
) {

    SubcomposeLayout(
        modifier = Modifier.fillMaxWidth()
    ) { constraints ->
        val spacingPx = spacing.dp.roundToPx()
        val availableWidth = constraints.maxWidth

        val buttonWidthsWithText = buttons.mapIndexed { index, config ->
            val placeable = subcompose("measure_text_$index") {
                ModuleActionButton(
                    config = config,
                    iconOnly = false,
                    opacity = opacity
                )
            }.first().measure(Constraints())
            placeable.width
        }

        val buttonWidthsIconOnly = buttons.mapIndexed { index, config ->
            val placeable = subcompose("measure_icon_$index") {
                ModuleActionButton(
                    config = config,
                    iconOnly = true,
                    opacity = opacity
                )
            }.first().measure(Constraints())
            placeable.width
        }

        val trailingWidthWithText = trailingButton?.let { config ->
            subcompose("measure_trailing_text") {
                ModuleActionButton(
                    config = config,
                    iconOnly = false,
                    opacity = opacity
                )
            }.first().measure(Constraints()).width
        } ?: 0

        val trailingWidthIconOnly = trailingButton?.let { config ->
            subcompose("measure_trailing_icon") {
                ModuleActionButton(
                    config = config,
                    iconOnly = true,
                    opacity = opacity
                )
            }.first().measure(Constraints()).width
        } ?: 0

        val totalSpacing = if (buttons.isNotEmpty() || trailingButton != null) {
            (buttons.size + (if (trailingButton != null) 1 else 0) - 1).coerceAtLeast(0) * spacingPx
        } else 0

        val minSpacerWidth = 8.dp.roundToPx()
        if (buttonWidthsIconOnly.sum() + trailingWidthIconOnly + totalSpacing > availableWidth) {
            val wrapped = subcompose("wrapped") {
                WrappedModuleButtons(buttons, trailingButton, opacity, spacing)
            }.first().measure(constraints)
            return@SubcomposeLayout layout(wrapped.width, wrapped.height) { wrapped.placeRelative(0, 0) }
        }

        var currentIconOnlyCount = 0
        for (i in 0..buttons.size) {
            val leftButtonsWidth = buttons.indices.sumOf { index ->
                if (index < i) buttonWidthsIconOnly[index] else buttonWidthsWithText[index]
            }

            val trailingWidth = if (trailingButton != null) {

                val totalWithTrailingText = leftButtonsWidth + trailingWidthWithText + totalSpacing + minSpacerWidth
                if (totalWithTrailingText <= availableWidth) {
                    trailingWidthWithText
                } else {
                    trailingWidthIconOnly
                }
            } else 0

            val totalWidth = leftButtonsWidth + trailingWidth + totalSpacing + minSpacerWidth

            if (totalWidth <= availableWidth) {
                currentIconOnlyCount = i
                break
            }
            currentIconOnlyCount = i + 1
        }

        val iconOnlyCount = currentIconOnlyCount.coerceAtMost(buttons.size)

        val leftButtonsWidth = buttons.indices.sumOf { index ->
            if (index < iconOnlyCount) buttonWidthsIconOnly[index] else buttonWidthsWithText[index]
        }
        val trailingIconOnly = if (trailingButton != null) {
            val totalWithText = leftButtonsWidth + trailingWidthWithText + totalSpacing + minSpacerWidth
            totalWithText > availableWidth
        } else false

        val finalPlaceables = buttons.mapIndexed { index, config ->
            subcompose("button_$index") {
                ModuleActionButton(
                    config = config,
                    iconOnly = index < iconOnlyCount,
                    opacity = opacity
                )
            }.first().measure(Constraints())
        }

        val trailingPlaceable = trailingButton?.let { config ->
            subcompose("trailing_button") {
                ModuleActionButton(
                    config = config,
                    iconOnly = trailingIconOnly,
                    opacity = opacity
                )
            }.first().measure(Constraints())
        }

        val layoutHeight = maxOf(
            finalPlaceables.maxOfOrNull { it.height } ?: 0,
            trailingPlaceable?.height ?: 0
        )

        layout(availableWidth, layoutHeight) {
            var xPosition = 0

            finalPlaceables.forEach { placeable ->
                placeable.placeRelative(xPosition, 0)
                xPosition += placeable.width + spacingPx
            }

            trailingPlaceable?.let { placeable ->
                placeable.placeRelative(availableWidth - placeable.width, 0)
            }
        }
    }
}

@Composable
private fun moduleButtonColors(opacity: Float): ButtonColors {
    val wallpaper = LocalFolkWallpaperTokens.current
    return if (wallpaper != null) {
        ButtonDefaults.filledTonalButtonColors(
            containerColor = wallpaper.selection.fill,
            contentColor = wallpaper.selection.contentColor,
        )
    } else {
        ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(
                alpha = (opacity + 0.3f).coerceAtMost(1f),
            ),
        )
    }
}

@Composable
private fun ModuleActionButton(
    config: ModuleButtonConfig,
    iconOnly: Boolean,
    opacity: Float,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = config.onClick,
        enabled = config.enabled,
        contentPadding = if (iconOnly) PaddingValues(12.dp) else ButtonDefaults.TextButtonContentPadding,
        modifier = modifier,
        colors = config.colors ?: moduleButtonColors(opacity)
    ) {
        Icon(
            imageVector = config.icon,
            contentDescription = config.contentDescription,
            modifier = Modifier.size(20.dp)
        )
        if (!iconOnly) {
            Spacer(Modifier.width(8.dp))
            Text(config.text)
        }
    }
}
