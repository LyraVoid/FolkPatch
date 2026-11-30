package me.bmax.apatch.ui.theme

import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import me.bmax.apatch.ui.theme.tokens.LocalFolkWallpaperTokens

@Composable
fun getCardElevation() = CardDefaults.cardElevation(
    defaultElevation = if (LocalFolkWallpaperTokens.current != null) 0.dp else 6.dp
)
