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
import me.bmax.apatch.util.isSELinuxPermissive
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

internal fun showsGridCardSettings(homeLayout: String?, statsTopLayout: String?): Boolean =
    homeLayout == "kernelsu" || (homeLayout == "stats" && statsTopLayout == "grid")

internal fun isSearchableSetting(
    entry: SettingEntry,
    availability: SettingsAvailability,
    canAuthenticate: Boolean = false,
    biometricLogin: Boolean = false,
    localBackup: Boolean = false,
    cloudBackup: Boolean = false,
    musicEnabled: Boolean = false,
    customTitle: Boolean = false,
    predictiveBackSupported: Boolean = true,
    floatingNavigation: Boolean = true,
    navigationGlass: Boolean = false,
    moduleBanners: Boolean = false,
    customModuleBanners: Boolean = false,
    homeLayout: String? = null,
    statsTopLayout: String? = null,
    listBadgeHidden: Boolean = false,
    gridBadgeHidden: Boolean = false,
    customBackground: Boolean = false,
    videoBackground: Boolean = false,
): Boolean {
    if (entry.category == SettingCategory.FUNCTION) {
        return availability.functionsReady &&
            (entry.key != "function_jailbreak" || availability.jailbreakAvailable)
    }
    val gridCard = showsGridCardSettings(homeLayout, statsTopLayout)
    val listCard = homeLayout != "focus" && !gridCard
    return when (entry.key) {
        "appearance_nav_layout", "module_kpm_status_badge", "security_clear_superkey",
        "security_no_store_superkey" -> availability.kernelReady
        "module_disable_update", "module_more_info", "module_fold_system", "module_batch_install",
        "module_simple_list", "module_spliced_card" -> availability.androidReady
        "appearance_floating_bar_style", "appearance_navbar_glass", "appearance_floating_auto_hide",
        "appearance_floating_swipe_hide" -> floatingNavigation
        "appearance_navbar_glass_blur", "appearance_navbar_glass_transparency", "appearance_navbar_glass_highlight",
        "appearance_navbar_glass_specular", "appearance_navbar_glass_glow", "appearance_navbar_glass_border" -> floatingNavigation && navigationGlass
        "appearance_folk_banner", "appearance_banner_opacity" -> moduleBanners
        "appearance_banner_api_mode" -> moduleBanners && customModuleBanners
        "appearance_stats_top_layout" -> homeLayout == "stats"
        "appearance_list_card_badge" -> listCard
        "appearance_custom_badge_text_list" -> listCard && !listBadgeHidden
        "appearance_grid_badge_text" -> gridCard && !gridBadgeHidden
        "appearance_grid_card_bg", "appearance_grid_card_check", "appearance_grid_card_text",
        "appearance_grid_card_mode" -> gridCard
        "appearance_video_background" -> customBackground
        "appearance_multi_background" -> customBackground && !videoBackground
        "behavior_hide_apatch_card" -> homeLayout != "focus"
        "security_biometric_login" -> canAuthenticate
        "security_strong_biometric" -> canAuthenticate && biometricLogin
        "backup_open_dir" -> localBackup
        "backup_webdav" -> cloudBackup
        "multimedia_music_auto_play", "multimedia_music_looping", "multimedia_music_volume" -> musicEnabled
        "general_custom_app_title" -> customTitle
        "general_predictive_back" -> predictiveBackSupported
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
internal fun rememberSettingsAvailability(checkRoot: Boolean = true): SettingsAvailability {
    val kernel by APApplication.kpStateLiveData.observeAsState(State.UNKNOWN_STATE)
    val android by APApplication.apStateLiveData.observeAsState(State.UNKNOWN_STATE)
    val initialized by APApplication.kpStateInitializedLiveData.observeAsState(false)
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh++ }
    val base = if (initialized) SettingsAvailability(kernel, android, rootReady = null)
    else SettingsAvailability(State.UNKNOWN_STATE, State.UNKNOWN_STATE, null)
    var checked by remember(kernel, android, initialized, refresh) { mutableStateOf(base) }
    LaunchedEffect(kernel, android, initialized, refresh) {
        if (checkRoot && initialized && base.androidReady) {
            checked = withContext(Dispatchers.IO) {
                val ready = runCatching { rootAvailable() }.getOrDefault(false)
                base.copy(
                    rootReady = ready,
                    jailbreakAvailable = ready &&
                        kernel != State.KERNELPATCH_INSTALLED &&
                        kernel != State.KERNELPATCH_NEED_UPDATE &&
                        runCatching { isSELinuxPermissive() }.getOrDefault(false),
                )
            }
        }
    }
    return checked
}
