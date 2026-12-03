package me.bmax.apatch.ui.screen.settings

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import me.bmax.apatch.APApplication
import androidx.compose.material.icons.outlined.*

@Composable
fun SecuritySettingsContent(
    snackBarHost: SnackbarHostState,
    kPatchReady: Boolean,
    authentication: Boolean = false,
    highlightKey: String? = null,
) {
    val prefs = APApplication.sharedPreferences
    val context = LocalContext.current

    if (authentication) {
        AuthenticationSettingsContent(highlightKey = highlightKey)
    }

    if (!authentication) {
        SecurityControlsSection(highlightKey = highlightKey)
    }
}
