package me.bmax.apatch.ui.screen.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.folk.FolkSettingsScaffold
import me.bmax.apatch.ui.navigation.Navigator
import me.bmax.apatch.util.APConfig
import me.bmax.apatch.util.ui.LocalSnackbarHost

@Composable
fun GeneralSettingsScreen(navigator: Navigator, highlightKey: String? = null) {
    val availability = LocalSettingsAvailability.current
    val kPatchReady = availability.kernelReady
    val aPatchReady = availability.functionsReady
    val scope = rememberCoroutineScope()

    var isGlobalNamespaceEnabled by rememberSaveable { mutableStateOf(false) }
    var namespaceLoaded by rememberSaveable { mutableStateOf(false) }

    suspend fun refreshNamespace() {
        val enabled = withContext(Dispatchers.IO) { APConfig.isGlobalNamespaceEnabled() }
        isGlobalNamespaceEnabled = enabled
        namespaceLoaded = true
    }

    LaunchedEffect(kPatchReady, aPatchReady) {
        if (kPatchReady && aPatchReady) refreshNamespace()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (kPatchReady && aPatchReady) scope.launch { refreshNamespace() }
    }

    val snackBarHost = LocalSnackbarHost.current

    FolkSettingsScaffold(
        title = stringResource(R.string.settings_category_general),
        onBack = { navigator.popBackStack() },
        snackbarHostState = snackBarHost,
    ) {
        item(key = "general_content") {
            GeneralSettingsContent(
                kPatchReady = kPatchReady,
                aPatchReady = aPatchReady,
                isGlobalNamespaceEnabled = isGlobalNamespaceEnabled,
                namespaceLoaded = namespaceLoaded,
                onGlobalNamespaceChange = { enabled ->
                    isGlobalNamespaceEnabled = enabled
                    scope.launch(Dispatchers.IO) {
                        if (!APConfig.setGlobalNamespaceEnabled(enabled)) {
                            withContext(Dispatchers.Main) { refreshNamespace() }
                        }
                    }
                },
                navigator = navigator,
                highlightKey = highlightKey,
            )
        }
    }
}
