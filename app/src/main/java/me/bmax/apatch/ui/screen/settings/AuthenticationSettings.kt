package me.bmax.apatch.ui.screen.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import me.bmax.apatch.R
import me.bmax.apatch.apApp
import me.bmax.apatch.data.security.SecurityTarget
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedSwitchItem
import me.bmax.apatch.ui.component.security.BiometricAuthenticator
import me.bmax.apatch.ui.component.security.LocalAppAuthenticator

/** App authentication settings, kept separate from the kernel security controls. */
@Composable
fun AuthenticationSettingsContent(
    highlightKey: String? = null,
) {
    val repository = apApp.securityRepository
    val state by repository.state.collectAsStateWithLifecycle()
    val authenticator = LocalAppAuthenticator.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var writing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(repository) { repository.initialize() }

    val supported = remember { BiometricAuthenticator.isSupported(context) }
    val editable = state.loaded && !state.storageError && !writing

    fun write(block: suspend () -> Boolean) {
        if (writing) return
        writing = true
        failed = false
        scope.launch {
            try {
                if (!block()) failed = true
            } finally {
                writing = false
            }
        }
    }

    SegmentedColumn(highlightKey = highlightKey) {
        item(key = "security_biometric") {
            SegmentedSwitchItem(
                icon = Icons.Outlined.Fingerprint,
                title = stringResource(R.string.security_biometric_title),
                summary = when {
                    !supported -> stringResource(R.string.security_biometric_unavailable)
                    failed -> stringResource(R.string.security_storage_error)
                    else -> stringResource(R.string.security_biometric_summary)
                },
                checked = state.config.enabled,
                enabled = editable && supported,
                onCheckedChange = { enabled -> write { authenticator.setEnabled(enabled) } },
            )
        }
    }

    if (state.config.enabled) {
        SegmentedColumn(
            title = stringResource(R.string.security_targets_section),
            highlightKey = highlightKey,
        ) {
            SecurityTarget.entries.forEach { target ->
                item(key = "security_target_${target.key}") {
                    SegmentedSwitchItem(
                        title = stringResource(target.titleRes),
                        summary = if (failed) stringResource(R.string.security_storage_error) else null,
                        checked = state.config.isProtected(target),
                        enabled = editable,
                        onCheckedChange = { wanted ->
                            write { authenticator.setTargetProtected(target, wanted) }
                        },
                    )
                }
            }
        }
    }
}
