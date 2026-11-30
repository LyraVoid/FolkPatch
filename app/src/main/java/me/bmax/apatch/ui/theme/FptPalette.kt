package me.bmax.apatch.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.json.JSONObject

internal object FptPalette {
    fun scheme(context: Context, json: JSONObject, dark: Boolean): ColorScheme =
        generateColorScheme(
            context = context,
            darkTheme = dark,
            colorGenerationMode = json.optString("colorGenerationMode", "custom"),
            dynamicColor = false,
            customColorScheme = themeSeed(json),
            colorStandard = json.optString("colorStandard", "M3E_2025"),
            colorStyle = json.optString("colorStyle", "TONAL_SPOT"),
        )

    fun seed(seed: Color, dark: Boolean): Color =
        generateColorScheme(
            context = me.bmax.apatch.apApp,
            darkTheme = dark,
            colorGenerationMode = "custom",
            dynamicColor = false,
            customColorScheme = "#" + seed.toArgbHex(),
            colorStandard = "M3E_2025",
            colorStyle = "TONAL_SPOT",
        ).primary
}

private fun Color.toArgbHex(): String =
    toArgb().toUInt().toString(16).padStart(8, '0')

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
