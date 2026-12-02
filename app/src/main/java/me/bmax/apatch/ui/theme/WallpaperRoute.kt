package me.bmax.apatch.ui.theme

import me.bmax.apatch.ui.navigation.Route


/**
 * The page route whose wallpaper is inherited by the current destination.
 *
 * A route with its own wallpaper wins. Otherwise the nearest mapped route in the back stack is
 * used, which keeps detail flows on the wallpaper of the page they were opened from.
 */
internal fun wallpaperRouteFor(
    backStack: List<Route>,
    fallbackRoute: Route?,
): Route? =
    backStack.asReversed().firstNotNullOfOrNull { it.wallpaperOwnerRoute() } ?: fallbackRoute

private fun Route.wallpaperOwnerRoute(): Route? = when (this) {
    Route.Home -> Route.Home
    Route.KPM -> Route.KPM
    Route.SuperUser -> Route.SuperUser
    Route.APM -> Route.APM
    Route.Settings -> Route.Settings

    is Route.Patches,
    Route.InstallMode,
    -> Route.Home

    Route.OnlineKPM -> Route.KPM

    Route.OnlineModule,
    is Route.RepoModuleDetail,
    is Route.BulkInstall,
    is Route.ModuleAction,
    -> Route.APM

    is Route.AppProfile,
    Route.SuAuditLog,
    Route.ScriptLibrary,
    is Route.ScriptExecution,
    Route.OnlineScript,
    -> Route.SuperUser

    Route.About,
    Route.ApiMarketplace,
    is Route.Appearance,
    is Route.BackupSettings,
    is Route.BehaviorSettings,
    Route.Faq,
    is Route.FunctionSettings,
    Route.FolkZygiskPanel,
    Route.SuiPermissions,
    Route.MountCleanup,
    is Route.GeneralSettings,
    Route.LanguagePicker,
    is Route.ModuleSettings,
    is Route.MultimediaSettings,
    Route.MyThemes,
    Route.Plugin,
    Route.OnlinePlugin,
    is Route.Security,
    Route.ThemeStore,
    Route.WallpaperGallery,
    -> Route.Settings

    else -> null
}
