package me.bmax.apatch.ui.theme

import org.json.JSONObject

internal fun themeSeed(json: JSONObject, fallback: String = "indigo"): String {
    val exact = when {
        json.has(ThemeSettingsMapping.KEY_COLOR) -> json.optInt(ThemeSettingsMapping.KEY_COLOR)
        json.has(ThemeSettingsMapping.LEGACY_KEY_COLOR) -> json.optInt(ThemeSettingsMapping.LEGACY_KEY_COLOR)
        json.has(ThemeSettingsMapping.OLD_LEGACY_KEY_COLOR) ->
            json.optInt(ThemeSettingsMapping.OLD_LEGACY_KEY_COLOR)
        else -> null
    }
    return exact?.let { "#" + it.toUInt().toString(16).padStart(8, '0') }
        ?: json.optString("customColor", fallback)
}
