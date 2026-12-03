package me.bmax.apatch.ui.theme

import android.content.SharedPreferences

internal fun removeLegacyContrastPreference(prefs: SharedPreferences) {
    if (prefs.contains("color_contrast")) prefs.edit().remove("color_contrast").apply()
}

private const val ClassicModeMigrated = "color_generation_mode_classic_migrated"

internal fun migrateClassicGenerationMode(prefs: SharedPreferences) {
    if (prefs.getBoolean(ClassicModeMigrated, false)) return
    prefs.edit().apply {
        if (prefs.getString("color_generation_mode", "custom") == "classic") {
            putString("color_generation_mode", "custom")
        }
        putBoolean(ClassicModeMigrated, true)
    }.apply()
}
