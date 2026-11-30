package me.bmax.apatch.ui.navigation

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import me.bmax.apatch.ui.theme.tokens.FolkDimens

internal val LocalPreviewBackSlot = staticCompositionLocalOf<((LayoutCoordinates) -> Unit)?> { null }

@Composable
internal fun PreviewBackSlot(content: @Composable () -> Unit = {}) {
    val locate = LocalPreviewBackSlot.current
    if (locate == null) {
        content()
    } else {
        Spacer(
            Modifier.size(FolkDimens.Size68, FolkDimens.Size48)
                .onGloballyPositioned(locate),
        )
    }
}
