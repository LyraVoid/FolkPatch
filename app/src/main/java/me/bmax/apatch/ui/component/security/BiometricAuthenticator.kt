package me.bmax.apatch.ui.component.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import kotlin.coroutines.resume

sealed interface BiometricResult {
    data object Success : BiometricResult
    data object Cancelled : BiometricResult
    data class Error(val code: Int) : BiometricResult
}

class BiometricAuthenticator(private val activity: FragmentActivity) {
    companion object {
        private val Authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG

        /** Only an enrolled strong biometric counts; a bare lock screen is not a fingerprint. */
        fun isSupported(context: Context): Boolean =
            BiometricManager.from(context).canAuthenticate(Authenticators) ==
                BiometricManager.BIOMETRIC_SUCCESS
    }

    suspend fun authenticate(): BiometricResult = withContext(Dispatchers.Main.immediate) {
        val available = BiometricManager.from(activity).canAuthenticate(Authenticators)
        if (available != BiometricManager.BIOMETRIC_SUCCESS) return@withContext BiometricResult.Error(available)
        suspendCancellableCoroutine<BiometricResult> { continuation ->
            val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        if (continuation.isActive) continuation.resume(BiometricResult.Success)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        val result = when (errorCode) {
                            BiometricPrompt.ERROR_CANCELED, BiometricPrompt.ERROR_USER_CANCELED,
                            BiometricPrompt.ERROR_NEGATIVE_BUTTON -> BiometricResult.Cancelled

                            else -> BiometricResult.Error(errorCode)
                        }
                        if (continuation.isActive) continuation.resume(result)
                    }

                    // A mismatch is not terminal: the system prompt remains open for another attempt.
                    override fun onAuthenticationFailed() = Unit
                })
            continuation.invokeOnCancellation { prompt.cancelAuthentication() }
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle(activity.getString(R.string.security_biometric_title))
                .setSubtitle(activity.getString(R.string.security_biometric_summary))
                .setAllowedAuthenticators(Authenticators)
                .setNegativeButtonText(activity.getString(android.R.string.cancel))
                .build()
            try {
                prompt.authenticate(info)
            } catch (_: Exception) {
                if (continuation.isActive) continuation.resume(BiometricResult.Error(BiometricPrompt.ERROR_HW_UNAVAILABLE))
            }
        }
    }
}
