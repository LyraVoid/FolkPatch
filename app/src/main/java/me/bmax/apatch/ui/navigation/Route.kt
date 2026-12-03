package me.bmax.apatch.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import me.bmax.apatch.ui.screen.patches.MODULE_TYPE
import me.bmax.apatch.ui.viewmodel.PatchesViewModel

@Serializable
sealed interface Route : NavKey {
    @Serializable
    data object APM : Route

    @Serializable
    data object About : Route

    @Serializable
    data object ApiMarketplace : Route

    @Serializable
    data class AppProfile(val packageName: String, val uid: Int) : Route

    @Serializable
    data class Appearance(val highlightKey: String? = null, val section: String? = null) : Route

    @Serializable
    data class BackupSettings(val highlightKey: String? = null) : Route

    @Serializable
    data object BackupList : Route

    @Serializable
    data class WebDavBrowser(val path: String = "") : Route

    @Serializable
    data class BehaviorSettings(val highlightKey: String? = null) : Route

    /**
     * [targetUris] carries a multi-module selection into the shared install log screen; the
     * first entry is installed first and [uri] is kept for the single-module case.
     */
    @Serializable
    data class Install(
        val uri: String,
        val moduleType: MODULE_TYPE,
        val external: Boolean = false,
        val targetUris: List<String> = emptyList(),
        val finishOnBack: Boolean = false,
    ) : Route

    @Serializable
    data object Faq : Route

    @Serializable
    data object FolkZygiskPanel : Route

    @Serializable
    data class FunctionSettings(val highlightKey: String? = null) : Route

    @Serializable
    data class GeneralSettings(val highlightKey: String? = null) : Route

    @Serializable
    data object Home : Route

    @Serializable
    data class Patches(val mode: PatchesViewModel.PatchMode) : Route

    @Serializable
    data object InstallMode : Route

    @Serializable
    data object KPM : Route

    @Serializable
    data object LanguagePicker : Route

    @Serializable
    data class ModuleAction(val moduleId: String) : Route

    @Serializable
    data class ModuleSettings(val highlightKey: String? = null) : Route

    @Serializable
    data object MountCleanup : Route

    @Serializable
    data class MultimediaSettings(val highlightKey: String? = null) : Route

    @Serializable
    data object MyThemes : Route

    @Serializable
    data object OnlineKPM : Route

    @Serializable
    data object OnlineModule : Route

    @Serializable
    data object OnlinePlugin : Route

    @Serializable
    data object OnlineScript : Route

    @Serializable
    data object Plugin : Route

    @Serializable
    data class RepoModuleDetail(val moduleId: String) : Route

    @Serializable
    data class ScriptExecution(val scriptId: String) : Route

    @Serializable
    data object ScriptLibrary : Route

    @Serializable
    data class Security(val highlightKey: String? = null, val authentication: Boolean = false) : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data object SuAuditLog : Route

    @Serializable
    data object SuiPermissions : Route

    @Serializable
    data object SuperUser : Route

    @Serializable
    data object ThemeStore : Route

    @Serializable
    data object WallpaperGallery : Route
}
