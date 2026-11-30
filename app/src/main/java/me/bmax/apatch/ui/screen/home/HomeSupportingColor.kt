package me.bmax.apatch.ui.screen.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import me.bmax.apatch.ui.theme.tokens.LocalFolkWallpaperTokens

/**
 * The muted text colour for a home card. A custom background lowers the panel's alpha, so a plain
 * outline grey no longer reads against it; the wallpaper material carries a supporting colour tuned
 * to its own fill, and only the opaque case falls back to the semantic grey.
 */
@Composable
internal fun homeSupportingColor(fallback: Color = MaterialTheme.colorScheme.onSurfaceVariant): Color =
    LocalFolkWallpaperTokens.current?.group?.supportingColor ?: fallback
