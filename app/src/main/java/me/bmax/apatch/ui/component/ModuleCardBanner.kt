package me.bmax.apatch.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import me.bmax.apatch.ui.theme.BackgroundConfig
import me.bmax.apatch.ui.theme.bannerFadeColor

internal fun moduleCardBannerAlpha(isWallpaperMode: Boolean, opacity: Float): Float = when {
    BackgroundConfig.isBannerCustomOpacityEnabled -> BackgroundConfig.bannerCustomOpacity
    isWallpaperMode -> (0.35f + (opacity - 0.2f) * 0.5f).coerceIn(0.25f, 0.6f)
    else -> 0.18f
}

@Composable
internal fun BoxScope.ModuleCardBanner(model: Any?, isWallpaperMode: Boolean, alpha: Float) {
    if (model == null) return
    val fadeColor = bannerFadeColor()
    Box(Modifier.matchParentSize()) {
        AsyncImage(
            model = model,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = alpha,
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    colors = listOf(
                        fadeColor.copy(alpha = 0f),
                        fadeColor.copy(alpha = if (isWallpaperMode) 0.5f else 0.8f),
                    ),
                    startY = 0f,
                    endY = Float.POSITIVE_INFINITY,
                ),
            ),
        )
    }
}
