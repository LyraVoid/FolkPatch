package me.bmax.apatch.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import me.bmax.apatch.ui.component.folk.folkPressScale
import me.bmax.apatch.ui.component.folk.navOrigin
import me.bmax.apatch.ui.theme.tokens.FolkDimens
import me.bmax.apatch.ui.theme.tokens.FolkShape
import me.bmax.apatch.ui.theme.tokens.LocalFolkWallpaperTokens
import me.bmax.apatch.ui.theme.tokens.WallpaperSurfaceRole

@Composable
internal fun ModuleCardFrame(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val cardColor = LocalFolkWallpaperTokens.current?.material(WallpaperSurfaceRole.Group, minimumAlpha = 0.35f)?.fill
        ?: MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f)
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val clickModifier = Modifier
        .fillMaxWidth()
        .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec())
        .navOrigin(cornerRadius = FolkDimens.Size20, color = cardColor, interactionSource = interactionSource)
        .folkPressScale(interactionSource)
        .combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onLongClick()
            },
        )
    if (LocalInsideSplicedGroup.current) {
        Box(modifier.then(clickModifier)) { content() }
    } else {
        Surface(
            modifier = modifier.clip(FolkShape.Corner20).then(clickModifier),
            shape = FolkShape.Corner20,
            color = cardColor,
            tonalElevation = FolkDimens.Size0,
            content = content,
        )
    }
}
