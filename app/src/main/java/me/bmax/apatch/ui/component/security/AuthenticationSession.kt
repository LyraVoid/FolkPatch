package me.bmax.apatch.ui.component.security

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import me.bmax.apatch.data.security.SecurityRepository

/** Activity-owned prompts never survive recreation and are dropped as soon as the app stops. */
class AuthenticationSession(
    private val activity: FragmentActivity,
    val repository: SecurityRepository,
) {
    private val mutableForeground =
        MutableStateFlow(activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    val foregroundState = mutableForeground.asStateFlow()
    private var activeJob: Job? = null
    private val biometric = BiometricAuthenticator(activity)

    val authenticator: AppAuthenticator = AppAuthenticatorImpl(
        repository,
        SystemClock::elapsedRealtime,
        { mutableForeground.value },
        { BiometricAuthenticator.isSupported(activity) },
        ::authenticate,
    )

    fun started() {
        mutableForeground.value = true
    }

    fun stopped() {
        mutableForeground.value = false
        authenticator.invalidate()
        activeJob?.cancel()
    }

    private suspend fun authenticate(): Boolean = withContext(Dispatchers.Main.immediate) {
        if (!mutableForeground.value) return@withContext false
        activeJob = currentCoroutineContext()[Job]
        try {
            biometric.authenticate() == BiometricResult.Success
        } finally {
            activeJob = null
        }
    }
}

@Composable
fun rememberAuthenticationSession(activity: FragmentActivity, repository: SecurityRepository): AuthenticationSession {
    val session = remember(activity, repository) { AuthenticationSession(activity, repository) }
    DisposableEffect(activity, session) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> session.started()
                Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_DESTROY -> session.stopped()
                else -> Unit
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose {
            activity.lifecycle.removeObserver(observer)
            session.stopped()
        }
    }
    LaunchedEffect(session) {
        repository.initialize()
        repository.state.collect { session.authenticator.invalidate() }
    }
    return session
}
