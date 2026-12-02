package me.bmax.apatch.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.window.OnBackInvokedDispatcher
import androidx.annotation.RequiresApi
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.compose.runtime.mutableStateOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import me.bmax.apatch.APApplication
import me.bmax.apatch.util.PermissionRequestHandler
import me.bmax.apatch.util.PermissionUtils
import me.bmax.apatch.R
import me.bmax.apatch.ui.navigation.CommitOnlyBackDispatcher
import me.bmax.apatch.ui.navigation.installNonPredictiveBackFallback

import androidx.compose.runtime.mutableStateListOf

class MainActivity : AppCompatActivity() {
    private var commitOnlyBackDispatcher: CommitOnlyBackDispatcher? = null
    private val predictiveBackEnabled by lazy {
        APApplication.sharedPreferences.getBoolean("predictive_back_enabled", true)
    }
    private var isLoading = true
    internal val incomingIntents = mutableStateListOf<Intent>()
    private lateinit var permissionHandler: PermissionRequestHandler
    internal val isLocked = mutableStateOf(true)
    private var isAuthenticated = false
    private var skipStartupAuthenticationForShare = false
    internal var coldFileEntry = false
        private set
    private var biometricPromptShowing = false
    private var startupSoundPlayed = false
    override fun dispatchTouchEvent(ev: android.view.MotionEvent?): Boolean {
        if (ev?.action == android.view.MotionEvent.ACTION_UP) {
            if (me.bmax.apatch.ui.theme.SoundEffectConfig.scope == me.bmax.apatch.ui.theme.SoundEffectConfig.SCOPE_GLOBAL) {
                me.bmax.apatch.util.SoundEffectManager.play(this)
            }
            if (me.bmax.apatch.ui.theme.VibrationConfig.scope == me.bmax.apatch.ui.theme.VibrationConfig.SCOPE_GLOBAL) {
                me.bmax.apatch.util.VibrationManager.vibrate(this)
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun getOnBackInvokedDispatcher(): OnBackInvokedDispatcher {
        val dispatcher = super.getOnBackInvokedDispatcher()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE || predictiveBackEnabled) {
            return dispatcher
        }
        return commitOnlyBackDispatcher ?: CommitOnlyBackDispatcher(dispatcher).also {
            commitOnlyBackDispatcher = it
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        coldFileEntry = false
        incomingIntents.add(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putParcelableArrayList("pending_navigation_intents", ArrayList(incomingIntents))
        outState.putBoolean("cold_file_entry", coldFileEntry)
        super.onSaveInstanceState(outState)
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    override fun onCreate(savedInstanceState: Bundle?) {

        installSplashScreen().setKeepOnScreenCondition { isLoading }

        // Safety net: force dismiss splash after 15 seconds to prevent permanent hang
        Handler(Looper.getMainLooper()).postDelayed({
            if (isLoading) {
                android.util.Log.w("MainActivity", "Splash safety net triggered - force dismissing")
                isLoading = false
            }
        }, 5_000)

        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !predictiveBackEnabled) {
            // Register before the UI so page, search and selection callbacks retain priority.
            installNonPredictiveBackFallback()
        }
        if (savedInstanceState == null) {
            intent?.let(incomingIntents::add)
            coldFileEntry = intent.action == Intent.ACTION_VIEW || intent.action == Intent.ACTION_SEND
            skipStartupAuthenticationForShare = intent.action == Intent.ACTION_SEND || intent.action == Intent.ACTION_SEND_MULTIPLE
        } else {
            coldFileEntry = savedInstanceState.getBoolean("cold_file_entry")
            @Suppress("DEPRECATION")
            incomingIntents.addAll(savedInstanceState.getParcelableArrayList<Intent>("pending_navigation_intents").orEmpty())
        }

        // 初始化权限处理器
        permissionHandler = PermissionRequestHandler(this)

        setupUI()
    }

    override fun onResume() {
        super.onResume()
        showBiometricPromptIfNeeded()
    }

    private fun showBiometricPromptIfNeeded() {
        if (isAuthenticated || biometricPromptShowing) return

        val prefs = APApplication.sharedPreferences
        val biometricLogin = prefs.getBoolean("biometric_login", false)
        val biometricManager = androidx.biometric.BiometricManager.from(this)
        val canAuthenticate = biometricManager.canAuthenticate(
            androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
        ) == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS

        val isShareIntent = skipStartupAuthenticationForShare
        if (biometricLogin && canAuthenticate && !isShareIntent) {
            isLocked.value = true
            biometricPromptShowing = true
            val biometricPrompt = androidx.biometric.BiometricPrompt(
                this,
                androidx.core.content.ContextCompat.getMainExecutor(this),
                object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        super.onAuthenticationError(errorCode, errString)
                        biometricPromptShowing = false
                        if (errorCode == androidx.biometric.BiometricPrompt.ERROR_USER_CANCELED) {
                            finishAndRemoveTask()
                        } else {
                            Handler(Looper.getMainLooper()).postDelayed({
                                if (!isAuthenticated && !biometricPromptShowing) {
                                    showBiometricPromptIfNeeded()
                                }
                            }, 300)
                        }
                    }

                    override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) {
                        super.onAuthenticationSucceeded(result)
                        isLocked.value = false
                        isAuthenticated = true
                        biometricPromptShowing = false
                        if (!startupSoundPlayed) {
                            startupSoundPlayed = true
                            me.bmax.apatch.util.SoundEffectManager.playStartup(this@MainActivity)
                        }
                    }
                })
            val promptInfo = androidx.biometric.BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.action_biometric))
                .setSubtitle(getString(R.string.msg_biometric))
                .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build()
            biometricPrompt.authenticate(promptInfo)
        } else if (!biometricLogin || !canAuthenticate || isShareIntent) {
            isAuthenticated = true
            isLocked.value = false
            if (!startupSoundPlayed) {
                startupSoundPlayed = true
                me.bmax.apatch.util.SoundEffectManager.playStartup(this)
            }
        }
    }

    private fun setupUI() {
        
        me.bmax.apatch.ui.theme.DisplaySettings.load(this)
        
        // 检查并请求权限
        if (!PermissionUtils.hasExternalStoragePermission(this) || 
            !PermissionUtils.hasWriteExternalStoragePermission(this)) {
            permissionHandler.requestPermissions(
                onGranted = {
                    // 权限已授予
                },
                onDenied = {
                    // 权限被拒绝，可以显示一个提示
                }
            )
        }

        setContent {
            MainActivityContent(this)
        }

        var splashDismissed = false
        val dismissSplash = {
            if (!splashDismissed) {
                splashDismissed = true
                isLoading = false
            }
        }
        APApplication.kpStateInitializedLiveData.observe(this, object : Observer<Boolean> {
            override fun onChanged(value: Boolean) {
                if (value) {
                    dismissSplash()
                }
            }
        })
        Handler(Looper.getMainLooper()).postDelayed({
            android.util.Log.w("MainActivity", "Splash timeout fallback triggered")
            dismissSplash()
        }, 3000)
    }
}
