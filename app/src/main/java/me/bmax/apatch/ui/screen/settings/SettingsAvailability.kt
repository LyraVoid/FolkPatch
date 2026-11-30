package me.bmax.apatch.ui.screen.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.APApplication.State
import me.bmax.apatch.util.isRealKernelPatchInstalled
import me.bmax.apatch.util.rootAvailable

internal data class SettingsAvailability(
    val kernel: State,
    val android: State,
    val rootReady: Boolean?,
    val jailbreakAvailable: Boolean = false,
) {
    val kernelReady get() = kernel == State.KERNELPATCH_INSTALLED || kernel == State.KERNELPATCH_NEED_UPDATE
    val androidReady get() = kernelReady &&
        (android == State.ANDROIDPATCH_INSTALLED || android == State.ANDROIDPATCH_NEED_UPDATE)
    val functionsReady get() = androidReady && rootReady == true
}

internal val LocalSettingsAvailability = staticCompositionLocalOf {
    SettingsAvailability(State.UNKNOWN_STATE, State.UNKNOWN_STATE, null)
}

internal fun isSearchableSetting(
    entry: SettingEntry,
    availability: SettingsAvailability,
    canAuthenticate: Boolean = false,
    biometricLogin: Boolean = false,
    localBackup: Boolean = false,
    cloudBackup: Boolean = false,
    musicEnabled: Boolean = false,
    newAppProfileEnabled: Boolean = false,
    customTitle: Boolean = false,
    predictiveBackSupported: Boolean = true,
): Boolean {
    if (entry.category == SettingCategory.FUNCTION) {
        return availability.functionsReady &&
            (entry.key != "function_jailbreak" || availability.jailbreakAvailable)
    }
    return when (entry.key) {
        "security_biometric_login" -> canAuthenticate
        "security_strong_biometric" -> canAuthenticate && biometricLogin
        "backup_open_dir" -> localBackup
        "backup_webdav" -> cloudBackup
        "multimedia_music_auto_play", "multimedia_music_looping", "multimedia_music_volume" -> musicEnabled
        "general_custom_app_title" -> customTitle
        "general_predictive_back" -> predictiveBackSupported
        "general_new_app_profile" -> availability.kernelReady && newAppProfileEnabled
        "general_app_list_scheme", "behavior_hide_su_path", "behavior_hide_kpatch_version",
        "behavior_hide_fingerprint", "behavior_hide_zygisk", "behavior_hide_mount",
        "behavior_badge_count", "behavior_legacy_su_page" -> availability.kernelReady
        "general_selinux_mode", "general_global_namespace", "general_magic_mount",
        "general_reset_su_path" -> availability.functionsReady
        "behavior_install_confirm", "behavior_module_shortcut", "behavior_stay_on_page" -> availability.androidReady
        else -> true
    }
}

@Composable
internal fun rememberSettingsAvailability(): SettingsAvailability {
    val kernel by APApplication.kpStateLiveData.observeAsState(State.UNKNOWN_STATE)
    val android by APApplication.apStateLiveData.observeAsState(State.UNKNOWN_STATE)
    val initialized by APApplication.kpStateInitializedLiveData.observeAsState(false)
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val base = if (initialized) SettingsAvailability(kernel, android, rootReady = null)
    else SettingsAvailability(State.UNKNOWN_STATE, State.UNKNOWN_STATE, null)
    var checked by remember(kernel, android, initialized, refresh) { mutableStateOf(base) }
    LaunchedEffect(kernel, android, initialized, refresh) {
        if (initialized && base.androidReady) {
            checked = withContext(Dispatchers.IO) {
                val ready = runCatching { rootAvailable() }.getOrDefault(false)
                base.copy(
                    rootReady = ready,
                    jailbreakAvailable = ready && runCatching { !isRealKernelPatchInstalled() }.getOrDefault(false),
                )
            }
        }
    }
    return checked
}
