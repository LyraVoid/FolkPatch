package me.bmax.apatch.ui.component.security

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import me.bmax.apatch.R
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.bmax.apatch.data.security.CredentialKind
import me.bmax.apatch.data.security.CredentialResult
import me.bmax.apatch.data.security.Credentials
import me.bmax.apatch.data.security.SecurityRepository
import kotlinx.coroutines.CancellationException


enum class AuthenticationVisualState { BIOMETRIC, PIN, PATTERN, BUSY, ERROR }

private val SwapSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
private val CellSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)

@Composable
private fun rememberMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE) > 0f
        }.getOrDefault(true)
    }
}

@Composable
fun AppAuthenticationScreen(
    state: AuthenticationVisualState,
    error: String?,
    enabled: Boolean,
    actionEnabled: Boolean,
    onVerify: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    credentialInput: (@Composable () -> Unit)? = null,
    fallbackAction: (@Composable () -> Unit)? = null,
) {
    val motion = rememberMotionEnabled()
    val busy = state == AuthenticationVisualState.BUSY
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            if (busy) {
                LinearWavyProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.secondaryContainer,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StateContent(state = state, error = error, motion = motion, credentialInput = credentialInput)
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onVerify,
                    enabled = enabled && actionEnabled && !busy,
                    modifier = Modifier
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        .height(56.dp),
                    shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                ) {
                    BusySwap(
                        busy = busy,
                        motion = motion,
                        idle = { Text(stringResource(R.string.security_unlock_action)) },
                        busyContent = {
                            LoadingIndicator(
                                modifier = Modifier.size(20.dp),
                                color = LocalContentColor.current,
                            )
                        },
                    )
                }
                fallbackAction?.invoke()
                TextButton(onClick = onCancel, enabled = !busy) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        }
    }
}

@Composable
private fun StateContent(
    state: AuthenticationVisualState,
    error: String?,
    motion: Boolean,
    credentialInput: (@Composable () -> Unit)?,
) {
    val direction = if (state == AuthenticationVisualState.BIOMETRIC) -1 else 1
    AnimatedContent(
        targetState = state,
        transitionSpec = {
            if (!motion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                (slideInHorizontally(tween(320)) { it / 6 * direction } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(220)) { -it / 6 * direction } + fadeOut(tween(140)))
            }
        },
        label = "authentication-state",
    ) { active ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (active != AuthenticationVisualState.BUSY) {
                val icon = when (active) {
                    AuthenticationVisualState.PIN -> Icons.Outlined.Lock
                    AuthenticationVisualState.PATTERN -> Icons.Outlined.Gesture
                    AuthenticationVisualState.ERROR -> Icons.Outlined.ErrorOutline
                    else -> Icons.Filled.Fingerprint
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = if (active == AuthenticationVisualState.ERROR) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
            Text(
                text = stringResource(R.string.security_unlock_title),
                style = MaterialTheme.typography.headlineMediumEmphasized,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(
                    when (active) {
                        AuthenticationVisualState.PIN -> R.string.security_pin_subtitle
                        AuthenticationVisualState.PATTERN -> R.string.security_pattern_subtitle
                        else -> R.string.security_biometric_summary
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (credentialInput != null &&
                (active == AuthenticationVisualState.PIN ||
                    active == AuthenticationVisualState.PATTERN ||
                    active == AuthenticationVisualState.BUSY)
            ) {
                credentialInput()
            }
            error?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun BusySwap(
    busy: Boolean,
    motion: Boolean,
    idle: @Composable () -> Unit,
    busyContent: @Composable () -> Unit,
) {
    AnimatedContent(
        targetState = busy,
        transitionSpec = {
            if (!motion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                (fadeIn(SwapSpring) + scaleIn(SwapSpring, initialScale = 0.92f)) togetherWith
                    (fadeOut(SwapSpring) + scaleOut(SwapSpring, targetScale = 0.96f))
            }
        },
        contentAlignment = Alignment.Center,
        label = "busy-swap",
    ) { isBusy ->
        if (isBusy) busyContent() else idle()
    }
}

/** One cell per digit, mirroring the reference OTP layout: equal weight, large shape, raised focus. */

@Composable
fun StartupCredentialScreen(
    kind: CredentialKind,
    repository: SecurityRepository,
    onVerified: () -> Unit,
    onCancel: () -> Unit,
) {
    CredentialChallenge(kind = kind, repository = repository, onVerified = onVerified, onCancel = onCancel)
}

@Composable
private fun CredentialChallenge(
    kind: CredentialKind,
    repository: SecurityRepository,
    onVerified: () -> Unit,
    onCancel: () -> Unit,
) {
    key(kind) {
        var pin by remember { mutableStateOf("") }
        var nodes by remember { mutableStateOf(emptyList<Int>()) }
        var busy by remember { mutableStateOf(false) }
        var result by remember { mutableStateOf<CredentialResult?>(null) }
        val scope = rememberCoroutineScope()
        val ready = when (kind) {
            CredentialKind.PIN -> Credentials.isValidPin(pin.toCharArray())
            CredentialKind.PATTERN -> nodes.size >= Credentials.PATTERN_NODES_MIN
        }

        fun submit() {
            if (busy) return
            val secret = when (kind) {
                CredentialKind.PIN -> pin.toCharArray().takeIf { Credentials.isValidPin(it) }
                CredentialKind.PATTERN -> Credentials.patternSecret(nodes, interpolate = true)
            } ?: return
            busy = true
            result = null
            scope.launch {
                try {
                    val outcome = try {
                        repository.verify(kind, secret)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        CredentialResult.StorageError
                    }
                    pin = ""
                    nodes = emptyList()
                    result = outcome
                } finally {
                    secret.fill('\u0000')
                    busy = false
                }
            }
        }

        LaunchedEffect(result) {
            when (val current = result) {
                CredentialResult.Success -> {
                    result = null
                    onVerified()
                }

                is CredentialResult.RetryAfter -> {
                    delay(current.millis)
                    if (result == current) result = null
                }

                else -> Unit
            }
        }

        val state = when {
            busy -> AuthenticationVisualState.BUSY
            kind == CredentialKind.PIN -> AuthenticationVisualState.PIN
            else -> AuthenticationVisualState.PATTERN
        }
        val error = when (result) {
            CredentialResult.Incorrect, CredentialResult.InvalidFormat -> stringResource(R.string.security_unlock_failed)
            is CredentialResult.RetryAfter ->
                stringResource(R.string.security_password_retry, ((result as CredentialResult.RetryAfter).millis + 999) / 1000)
            CredentialResult.StorageError -> stringResource(R.string.security_storage_error)
            CredentialResult.Unavailable, CredentialResult.AlreadySet -> stringResource(R.string.security_password_unavailable)
            else -> null
        }
        val inputEnabled = !busy && result !is CredentialResult.RetryAfter

        AppAuthenticationScreen(
            state = state,
            error = error,
            enabled = inputEnabled,
            actionEnabled = ready && inputEnabled,
            onVerify = ::submit,
            onCancel = onCancel,
            credentialInput = {
                when (kind) {
                    CredentialKind.PIN -> PinPad(
                        value = pin,
                        length = Credentials.PIN_LENGTH_LONG,
                        enabled = inputEnabled,
                        isError = error != null,
                        onValueChange = { pin = it; result = null },
                        onComplete = ::submit,
                    )

                    CredentialKind.PATTERN -> PatternGrid(
                        nodes = nodes,
                        enabled = inputEnabled,
                        isError = error != null,
                        modifier = Modifier.widthIn(max = 320.dp),
                        onNodesChange = { nodes = it; result = null },
                        onComplete = { final -> nodes = final; result = null; submit() },
                    )
                }
            },
        )
    }
}
