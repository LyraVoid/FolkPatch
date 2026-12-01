package me.bmax.apatch.ui.component.folk

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
fun FolkLogEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
) {
    FolkStateView(title = title, modifier = modifier, icon = icon, hint = hint)
}
