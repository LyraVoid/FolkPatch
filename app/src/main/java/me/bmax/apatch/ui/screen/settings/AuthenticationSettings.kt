package me.bmax.apatch.ui.screen.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Password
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
import me.bmax.apatch.data.security.AuthMethod
import me.bmax.apatch.data.security.CredentialKind
import me.bmax.apatch.data.security.CredentialStatus
import me.bmax.apatch.data.security.SecurityTarget
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedChoiceMenu
import me.bmax.apatch.ui.component.SegmentedPreferenceItem
import me.bmax.apatch.ui.component.SegmentedSwitchItem
import me.bmax.apatch.ui.component.security.BiometricAuthenticator
import me.bmax.apatch.ui.component.security.CredentialRemovalDialog
import me.bmax.apatch.ui.component.security.CredentialSetupDialog
import me.bmax.apatch.ui.component.security.LocalAppAuthenticator

/** App authentication settings, kept separate from the kernel security controls. */
@Composable
fun AuthenticationSettingsContent(
    flat: Boolean = false,
    highlightKey: String? = null,
) {
    val repository = apApp.securityRepository
    val state by repository.state.collectAsStateWithLifecycle()
    val authenticator = LocalAppAuthenticator.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var setup by remember { mutableStateOf<CredentialKind?>(null) }
    var removal by remember { mutableStateOf<CredentialKind?>(null) }
    var writing by remember { mutableStateOf(false) }
    var changeFailed by remember { mutableStateOf(false) }
    var failedTarget by remember { mutableStateOf<SecurityTarget?>(null) }
    LaunchedEffect(repository) { repository.initialize() }

    val editable = state.loaded && !state.storageError && !writing
    // A fingerprint option only exists where the hardware and enrolment do.
    val biometricSupported = remember { BiometricAuthenticator.isSupported(context) }
    val methods = remember(biometricSupported) {
        AuthMethod.entries.filter { it != AuthMethod.BIOMETRIC || biometricSupported }
    }
    val methodLabels = methods.map { method ->
        stringResource(
            when (method) {
                AuthMethod.NONE -> R.string.security_method_none
                AuthMethod.BIOMETRIC -> R.string.security_method_biometric
                AuthMethod.PIN -> R.string.security_method_pin
                AuthMethod.PATTERN -> R.string.security_method_pattern
            },
        )
    }
    val pinReady = state.pinStatus == CredentialStatus.READY
    val patternReady = state.patternStatus == CredentialStatus.READY

    SegmentedColumn(
        title = stringResource(R.string.settings_section_security_credentials),
        flat = flat,
        highlightKey = highlightKey,
    ) {
        item(key = "security_default_method") {
            SegmentedChoiceMenu(
                title = stringResource(R.string.security_default_method),
                icon = when (state.config.defaultMethod) {
                    AuthMethod.BIOMETRIC -> Icons.Filled.Fingerprint
                    AuthMethod.PIN -> Icons.Filled.Password
                    AuthMethod.PATTERN -> Icons.Filled.Gesture
                    AuthMethod.NONE -> Icons.Filled.LockOpen
                },
                summary = stringResource(
                    if (changeFailed) R.string.security_method_change_failed
                    else R.string.security_default_method_summary
                ),
                choices = methods.mapIndexed { index, method -> method to methodLabels[index] },
                selected = state.config.defaultMethod,
                enabled = editable,
                onSelect = { method ->
                    if (!writing) {
                        writing = true
                        changeFailed = false
                        scope.launch {
                            try {
                                changeFailed = !authenticator.changeDefault(method)
                            } finally {
                                writing = false
                            }
                        }
                    }
                },
            )
        }
        item(key = "security_pin") {
            SegmentedPreferenceItem(
                title = stringResource(if (pinReady) R.string.security_pin_change else R.string.security_pin_set),
                summary = stringResource(if (pinReady) R.string.security_pin_configured else R.string.security_pin_absent),
                icon = Icons.Filled.Password,
                enabled = editable,
                onClick = { setup = CredentialKind.PIN },
            )
        }
        item(key = "security_pattern") {
            SegmentedPreferenceItem(
                title = stringResource(if (patternReady) R.string.security_pattern_change else R.string.security_pattern_set),
                summary = stringResource(
                    if (patternReady) R.string.security_pattern_configured else R.string.security_pattern_absent
                ),
                icon = Icons.Filled.Gesture,
                enabled = editable,
                onClick = { setup = CredentialKind.PATTERN },
            )
        }
        if (pinReady) item(key = "security_pin_clear") {
            SegmentedPreferenceItem(
                title = stringResource(R.string.security_pin_clear),
                enabled = editable,
                onClick = { removal = CredentialKind.PIN },
            )
        }
        if (patternReady) item(key = "security_pattern_clear") {
            SegmentedPreferenceItem(
                title = stringResource(R.string.security_pattern_clear),
                enabled = editable,
                onClick = { removal = CredentialKind.PATTERN },
            )
        }
    }

    SegmentedColumn(
        title = stringResource(R.string.settings_section_security_targets),
        flat = flat,
        highlightKey = highlightKey,
    ) {
        SecurityTarget.entries.forEach { target ->
            item(key = "security_target_${target.key}") {
                val protected = state.config.methodFor(target) != AuthMethod.NONE
                SegmentedSwitchItem(
                    title = stringResource(target.titleRes),
                    summary = stringResource(
                        when {
                            failedTarget == target -> R.string.security_method_change_failed
                            protected -> R.string.security_target_protected_summary
                            else -> R.string.security_target_unprotected_summary
                        }
                    ),
                    checked = protected,
                    enabled = editable,
                    onCheckedChange = { wanted ->
                        if (!writing) {
                            writing = true
                            failedTarget = null
                            scope.launch {
                                try {
                                    if (!authenticator.setTargetProtected(target, wanted)) failedTarget = target
                                } finally {
                                    writing = false
                                }
                            }
                        }
                    },
                )
            }
        }
    }

    setup?.let { kind ->
        CredentialSetupDialog(
            kind = kind,
            repository = repository,
            changing = state.statusOf(kind) == CredentialStatus.READY,
            onDismiss = { setup = null },
            onDone = { setup = null },
        )
    }
    removal?.let { kind ->
        CredentialRemovalDialog(
            kind = kind,
            repository = repository,
            onDismiss = { removal = null },
            onDone = { removal = null },
        )
    }
}

@Composable
fun FingerprintMethodIcon(): androidx.compose.ui.graphics.vector.ImageVector = Icons.Filled.Fingerprint
