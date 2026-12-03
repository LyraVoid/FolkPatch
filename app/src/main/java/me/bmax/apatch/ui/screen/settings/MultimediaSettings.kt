package me.bmax.apatch.ui.screen.settings

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultimediaSettingsContent(
    snackBarHost: SnackbarHostState,
    highlightKey: String? = null,
) {
    MultimediaMusicSection(snackBarHost = snackBarHost, highlightKey = highlightKey)
    MultimediaSoundSection(snackBarHost = snackBarHost, highlightKey = highlightKey)
}
