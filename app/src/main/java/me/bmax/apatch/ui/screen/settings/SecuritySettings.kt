package me.bmax.apatch.ui.screen.settings

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*

@Composable
fun SecuritySettingsContent(
    snackBarHost: SnackbarHostState,
    kPatchReady: Boolean,
    authentication: Boolean = false,
    highlightKey: String? = null,
) {
    if (authentication) {
        AuthenticationSettingsContent(highlightKey = highlightKey)
    }

    if (!authentication) {
        SecurityControlsSection(highlightKey = highlightKey)
    }
}
