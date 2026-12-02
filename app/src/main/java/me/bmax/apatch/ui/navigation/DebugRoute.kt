package me.bmax.apatch.ui.navigation

internal fun debugRoute(name: String): Route? = when (name) {
    "a_p_module_screen" -> Route.APM
    "about_screen" -> Route.About
    "api_marketplace_screen" -> Route.ApiMarketplace
    "apm_bulk_install_screen" -> Route.BulkInstall()
    "appearance_settings_screen" -> Route.Appearance()
    "backup_settings_screen" -> Route.BackupSettings()
    "behavior_settings_screen" -> Route.BehaviorSettings()
    "faq_screen" -> Route.Faq
    "folk_zygisk_panel_screen" -> Route.FolkZygiskPanel
    "function_settings_screen" -> Route.FunctionSettings()
    "general_settings_screen" -> Route.GeneralSettings()
    "home_screen" -> Route.Home
    "install_mode_select_screen" -> Route.InstallMode
    "k_p_module_screen" -> Route.KPM
    "language_picker_screen" -> Route.LanguagePicker
    "module_settings_screen" -> Route.ModuleSettings()
    "mount_cleanup_screen" -> Route.MountCleanup
    "multimedia_settings_screen" -> Route.MultimediaSettings()
    "my_themes_screen" -> Route.MyThemes
    "online_k_p_m_screen" -> Route.OnlineKPM
    "online_module_screen" -> Route.OnlineModule
    "online_plugin_screen" -> Route.OnlinePlugin
    "online_script_screen" -> Route.OnlineScript
    "plugin_screen" -> Route.Plugin
    "script_library_screen" -> Route.ScriptLibrary
    "security_settings_screen" -> Route.Security()
    "setting_screen" -> Route.Settings
    "su_audit_log_screen" -> Route.SuAuditLog
    "sui_permissions_screen" -> Route.SuiPermissions
    "super_user_screen" -> Route.SuperUser
    "theme_store_screen" -> Route.ThemeStore
    "wallpaper_gallery_screen" -> Route.WallpaperGallery
    else -> null
}
