package me.bmax.apatch.ui.navigation

import androidx.compose.runtime.Composable
import me.bmax.apatch.ui.screen.home.HomeScreen
import me.bmax.apatch.ui.screen.misc.AboutScreen
import me.bmax.apatch.ui.screen.misc.AppProfileScreen
import me.bmax.apatch.ui.screen.misc.FaqScreen
import me.bmax.apatch.ui.screen.misc.SettingScreen
import me.bmax.apatch.ui.screen.module.APModuleScreen
import me.bmax.apatch.ui.screen.module.ExecuteAPMActionScreen
import me.bmax.apatch.ui.screen.module.KPModuleScreen
import me.bmax.apatch.ui.screen.module.OnlineKPMScreen
import me.bmax.apatch.ui.screen.module.OnlineModuleScreen
import me.bmax.apatch.ui.screen.module.RepoModuleDetailScreen
import me.bmax.apatch.ui.screen.patches.InstallModeSelectScreen
import me.bmax.apatch.ui.screen.patches.InstallScreen
import me.bmax.apatch.ui.screen.patches.Patches
import me.bmax.apatch.ui.screen.plugin.OnlinePluginScreen
import me.bmax.apatch.ui.screen.plugin.PluginScreen
import me.bmax.apatch.ui.screen.script.OnlineScriptScreen
import me.bmax.apatch.ui.screen.script.ScriptExecutionLogScreen
import me.bmax.apatch.ui.screen.script.ScriptLibraryScreen
import me.bmax.apatch.ui.screen.settings.AppearanceSettingsScreen
import me.bmax.apatch.ui.screen.settings.BackupListScreen
import me.bmax.apatch.ui.screen.settings.BackupSettingsScreen
import me.bmax.apatch.ui.screen.settings.WebDavBrowserScreen
import me.bmax.apatch.ui.screen.settings.BehaviorSettingsScreen
import me.bmax.apatch.ui.screen.settings.FunctionSettingsScreen
import me.bmax.apatch.ui.screen.settings.GeneralSettingsScreen
import me.bmax.apatch.ui.screen.settings.LanguagePickerScreen
import me.bmax.apatch.ui.screen.settings.ModuleSettingsScreen
import me.bmax.apatch.ui.screen.settings.MountCleanupScreen
import me.bmax.apatch.ui.screen.settings.MultimediaSettingsScreen
import me.bmax.apatch.ui.screen.settings.SecuritySettingsScreen
import me.bmax.apatch.ui.screen.sui.SuiPermissionsScreen
import me.bmax.apatch.ui.screen.superuser.SuAuditLogScreen
import me.bmax.apatch.ui.screen.superuser.SuperUserScreen
import me.bmax.apatch.ui.screen.theme.ApiMarketplaceScreen
import me.bmax.apatch.ui.screen.theme.MyThemesScreen
import me.bmax.apatch.ui.screen.theme.ThemeStoreScreen
import me.bmax.apatch.ui.screen.wallpaper.WallpaperGalleryScreen
import me.bmax.apatch.ui.screen.zygisk.FolkZygiskPanelScreen

@Composable
internal fun RouteContent(route: Route, navigator: Navigator) {
    when (route) {
        Route.APM -> APModuleScreen(navigator)
        Route.About -> AboutScreen(navigator)
        Route.ApiMarketplace -> ApiMarketplaceScreen(navigator)
        is Route.AppProfile -> AppProfileScreen(navigator, route.packageName, route.uid)
        is Route.Appearance -> AppearanceSettingsScreen(navigator, route.highlightKey, route.section)
        is Route.BackupSettings -> BackupSettingsScreen(navigator, { navigator.navigate(Route.BackupList) }, route.highlightKey)
        Route.BackupList -> BackupListScreen(navigator)
        is Route.WebDavBrowser -> WebDavBrowserScreen(navigator, route.path)
        is Route.BehaviorSettings -> BehaviorSettingsScreen(navigator, route.highlightKey)
        Route.Faq -> FaqScreen(navigator)
        Route.FolkZygiskPanel -> FolkZygiskPanelScreen(navigator)
        is Route.FunctionSettings -> FunctionSettingsScreen(navigator, route.highlightKey)
        is Route.GeneralSettings -> GeneralSettingsScreen(navigator, route.highlightKey)
        Route.Home -> HomeScreen(navigator)
        is Route.Install -> InstallScreen(navigator, route)
        Route.InstallMode -> InstallModeSelectScreen(navigator)
        Route.KPM -> KPModuleScreen(navigator)
        Route.LanguagePicker -> LanguagePickerScreen(navigator)
        is Route.ModuleAction -> ExecuteAPMActionScreen(navigator, route.moduleId)
        is Route.ModuleSettings -> ModuleSettingsScreen(navigator, route.highlightKey)
        Route.MountCleanup -> MountCleanupScreen(navigator)
        is Route.MultimediaSettings -> MultimediaSettingsScreen(navigator, route.highlightKey)
        Route.MyThemes -> MyThemesScreen(navigator)
        Route.OnlineKPM -> OnlineKPMScreen(navigator)
        Route.OnlineModule -> OnlineModuleScreen(navigator)
        Route.OnlinePlugin -> OnlinePluginScreen(navigator)
        Route.OnlineScript -> OnlineScriptScreen(navigator)
        is Route.Patches -> Patches(route.mode)
        Route.Plugin -> PluginScreen(navigator)
        is Route.RepoModuleDetail -> RepoModuleDetailScreen(navigator, route.moduleId)
        is Route.ScriptExecution -> ScriptExecutionLogScreen(navigator, route.scriptId)
        Route.ScriptLibrary -> ScriptLibraryScreen(navigator)
        is Route.Security -> SecuritySettingsScreen(navigator, route.highlightKey, route.authentication)
        Route.Settings -> SettingScreen(navigator)
        Route.SuAuditLog -> SuAuditLogScreen(navigator)
        Route.SuiPermissions -> SuiPermissionsScreen(navigator)
        Route.SuperUser -> SuperUserScreen(navigator)
        Route.ThemeStore -> ThemeStoreScreen(navigator)
        Route.WallpaperGallery -> WallpaperGalleryScreen(navigator)
    }
}
