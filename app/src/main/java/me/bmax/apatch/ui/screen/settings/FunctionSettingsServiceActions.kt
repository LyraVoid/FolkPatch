package me.bmax.apatch.ui.screen.settings

import android.content.Context
import androidx.compose.runtime.Stable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.util.installJailbreak
import me.bmax.apatch.util.restartFramework
import me.bmax.apatch.util.ui.showToast

@Stable
internal class FunctionSettingsServiceActions(
    private val context: Context,
    private val scope: CoroutineScope,
    private val state: FunctionSettingsState,
) {
    fun onJailbreakChange(enabled: Boolean) {
        scope.launch(Dispatchers.IO) {
            if (enabled) {
                val success = installJailbreak()
                withContext(Dispatchers.Main) {
                    if (success) {
                        state.jailbreakEnabled.value = true
                        APApplication.sharedPreferences.edit()
                            .putBoolean("jailbreak_enabled", true)
                            .apply()
                        showToast(context, R.string.jailbreak_triggered)
                        state.showJailbreakSoftRebootDialog.value = true
                    } else {
                        showToast(context, R.string.settings_jailbreak_failed)
                    }
                }
            } else {
                APApplication.sharedPreferences.edit()
                    .putBoolean("jailbreak_enabled", false)
                    .apply()
                withContext(Dispatchers.Main) {
                    state.jailbreakEnabled.value = false
                }
            }
        }
    }

    fun onJailbreakSoftRebootConfirm() {
        state.showJailbreakSoftRebootDialog.value = false
        restartFramework()
    }

    fun onJailbreakSoftRebootDismiss() {
        state.showJailbreakSoftRebootDialog.value = false
    }
}
