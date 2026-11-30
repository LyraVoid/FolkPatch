package me.bmax.apatch.ui.theme

import android.content.Context
import com.materialkolor.PaletteStyle
import me.bmax.apatch.APApplication
import org.json.JSONObject

internal interface ThemeSettingsStore {
    var customColor: String
    var exactColor: Int?
    var dynamicColor: Boolean
    var colorGenerationMode: String
    var colorStandard: String
    var colorStyle: String
    var colorContrast: String
    var nightModeEnabled: Boolean
    var nightModeFollowSys: Boolean
    var statsTopLayout: String
    var listWorkingCardModeHidden: Boolean
    var homeLayoutStyle: String
    var language: String
}

internal object ThemeSettingsMapping {
    internal const val KEY_COLOR = "folkpatch_keyColor"
    internal const val LEGACY_KEY_COLOR = "finasu_keyColor"
    internal const val OLD_LEGACY_KEY_COLOR = "folksu_keyColor"
    internal const val PREF_KEY_COLOR = "theme_key_color"

    val importDefaults: Map<String, Any> = mapOf(
        "customColor" to "indigo",
        "homeLayoutStyle" to "circle",
        "statsTopLayout" to "list",
        "nightModeEnabled" to true,
        "nightModeFollowSys" to true,
        "useSystemDynamicColor" to true,
        "colorGenerationMode" to "classic",
        "colorStandard" to "MD3_2021",
        "colorStyle" to "TONAL_SPOT",
        "colorContrast" to "STANDARD",
        "isListWorkingCardModeHidden" to false,
    )

    val colors = linkedMapOf(
        "indigo" to 0xFF4355B9,
        "blue" to 0xFF0061A4,
        "light_blue" to 0xFF006493,
        "cyan" to 0xFF006876,
        "teal" to 0xFF006A60,
        "green" to 0xFF006E1A,
        "light_green" to 0xFF006C48,
        "lime" to 0xFF5B6300,
        "yellow" to 0xFF695F00,
        "amber" to 0xFF785900,
        "orange" to 0xFF8B5000,
        "deep_orange" to 0xFFB02F00,
        "red" to 0xFFBB1614,
        "pink" to 0xFFBC004B,
        "purple" to 0xFF9A25AE,
        "deep_purple" to 0xFF6F43C0,
        "brown" to 0xFF9A4522,
        "blue_grey" to 0xFF00668A,
        "sakura" to 0xFF9B404F,
        "ink_wash" to 0xFF424242,
    ).mapValues { it.value.toInt() }

    val styles: Map<String, PaletteStyle> = PaletteStyle.entries.associateBy { style ->
        style.name.replace(Regex("([a-z])([A-Z])"), "$1_$2").uppercase()
    }

    fun write(
        json: JSONObject,
        store: ThemeSettingsStore = PreferenceThemeSettingsStore,
    ) {
        writeColors(json, store)
        writeInterface(json, store)
        writeLanguage(json, store)
    }

    fun writeColors(json: JSONObject, store: ThemeSettingsStore = PreferenceThemeSettingsStore) {
        json.put("customColor", store.customColor.takeIf(colors::containsKey) ?: "indigo")
        store.exactColor?.let { json.put(KEY_COLOR, it) }
        json.remove(LEGACY_KEY_COLOR)
        json.remove(OLD_LEGACY_KEY_COLOR)
        json.put("useSystemDynamicColor", store.dynamicColor)
        json.put("colorGenerationMode", store.colorGenerationMode)
        json.put("colorStandard", store.colorStandard)
        json.put(
            "colorStyle",
            styles.entries.firstOrNull { it.value.name == store.colorStyle }?.key ?: "TONAL_SPOT",
        )
        json.put("colorContrast", store.colorContrast)
    }

    fun writeInterface(json: JSONObject, store: ThemeSettingsStore = PreferenceThemeSettingsStore) {
        json.put("nightModeEnabled", store.nightModeEnabled)
        json.put("nightModeFollowSys", store.nightModeFollowSys)
        json.put("statsTopLayout", store.statsTopLayout)
        json.put("isListWorkingCardModeHidden", store.listWorkingCardModeHidden)
        json.put("homeLayoutStyle", store.homeLayoutStyle)
    }

    fun writeLanguage(json: JSONObject, store: ThemeSettingsStore = PreferenceThemeSettingsStore) {
        json.put("appLanguage", store.language)
    }

    fun apply(json: JSONObject, store: ThemeSettingsStore = PreferenceThemeSettingsStore) {
        applyColors(json, store)
        applyInterface(json, store)
    }

    fun applyColors(json: JSONObject, store: ThemeSettingsStore = PreferenceThemeSettingsStore) {
        if (json.has("customColor")) {
            json.optString("customColor").takeIf(colors::containsKey)?.let { store.customColor = it }
        }
        val exact = when {
            json.has(KEY_COLOR) -> json.optInt(KEY_COLOR)
            json.has(LEGACY_KEY_COLOR) -> json.optInt(LEGACY_KEY_COLOR)
            json.has(OLD_LEGACY_KEY_COLOR) -> json.optInt(OLD_LEGACY_KEY_COLOR)
            else -> null
        }
        store.exactColor = exact
        if (json.has("useSystemDynamicColor")) {
            store.dynamicColor = json.optBoolean("useSystemDynamicColor")
        }
        if (json.has("colorGenerationMode")) store.colorGenerationMode = json.optString("colorGenerationMode")
        if (json.has("colorStandard")) {
            store.colorStandard = if (json.optString("colorStandard") == "M3E_2025") {
                "M3E_2025"
            } else {
                "MD3_2021"
            }
        }
        if (json.has("colorStyle")) {
            json.optString("colorStyle").takeIf(styles::containsKey)?.let {
                store.colorStyle = styles.getValue(it).name
            }
        }
        if (json.has("colorContrast")) {
            store.colorContrast = json.optString("colorContrast", "STANDARD")
        }
    }

    fun applyInterface(json: JSONObject, store: ThemeSettingsStore = PreferenceThemeSettingsStore) {
        if (json.has("nightModeEnabled")) store.nightModeEnabled = json.optBoolean("nightModeEnabled")
        if (json.has("nightModeFollowSys")) {
            store.nightModeFollowSys = json.optBoolean("nightModeFollowSys")
        }
        if (json.has("statsTopLayout")) {
            json.optString("statsTopLayout").takeIf { it in setOf("list", "grid") }?.let {
                store.statsTopLayout = it
            }
        }
        if (json.has("isListWorkingCardModeHidden")) {
            store.listWorkingCardModeHidden = json.optBoolean("isListWorkingCardModeHidden")
        }
        themeHomeLayout(json)?.let { store.homeLayoutStyle = it }
    }

    fun reset(store: ThemeSettingsStore = PreferenceThemeSettingsStore) {
        store.nightModeEnabled = true
        store.nightModeFollowSys = true
        store.dynamicColor = true
        store.customColor = "indigo"
        store.exactColor = null
        store.homeLayoutStyle = APApplication.HOME_LAYOUT_STYLE_DEFAULT
        store.statsTopLayout = "list"
        store.colorGenerationMode = "custom"
        store.colorStandard = "M3E_2025"
        store.colorStyle = PaletteStyle.TonalSpot.name
        store.colorContrast = "STANDARD"
        store.listWorkingCardModeHidden = false
    }

    fun applyLanguage(json: JSONObject, store: ThemeSettingsStore = PreferenceThemeSettingsStore) {
        if (json.has("appLanguage")) store.language = json.optString("appLanguage")
    }
}

private object PreferenceThemeSettingsStore : ThemeSettingsStore {
    private val prefs get() = APApplication.sharedPreferences

    override var customColor: String
        get() = prefs.getString("custom_color", "indigo") ?: "indigo"
        set(value) = prefs.edit().putString("custom_color", value).apply()

    override var exactColor: Int?
        get() = prefs.getInt(ThemeSettingsMapping.PREF_KEY_COLOR, Int.MIN_VALUE)
            .takeUnless { it == Int.MIN_VALUE }
        set(value) = prefs.edit().apply {
            if (value == null) remove(ThemeSettingsMapping.PREF_KEY_COLOR)
            else putInt(ThemeSettingsMapping.PREF_KEY_COLOR, value)
            remove("theme_keyColor")
            remove(ThemeSettingsMapping.LEGACY_KEY_COLOR)
            remove(ThemeSettingsMapping.OLD_LEGACY_KEY_COLOR)
        }.apply()

    override var dynamicColor: Boolean
        get() = prefs.getBoolean("use_system_color_theme", true)
        set(value) = prefs.edit().putBoolean("use_system_color_theme", value).apply()

    override var colorGenerationMode: String
        get() = prefs.getString("color_generation_mode", "custom") ?: "custom"
        set(value) = prefs.edit().putString("color_generation_mode", value).apply()

    override var colorStandard: String
        get() = prefs.getString("color_standard", "M3E_2025") ?: "M3E_2025"
        set(value) = prefs.edit().putString("color_standard", value).apply()

    override var colorStyle: String
        get() = prefs.getString("color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
        set(value) = prefs.edit().putString("color_style", value).apply()

    override var colorContrast: String
        get() = prefs.getString("color_contrast", "STANDARD") ?: "STANDARD"
        set(value) = prefs.edit().putString("color_contrast", value).apply()

    override var nightModeEnabled: Boolean
        get() = prefs.getBoolean("night_mode_enabled", true)
        set(value) = prefs.edit().putBoolean("night_mode_enabled", value).apply()

    override var nightModeFollowSys: Boolean
        get() = prefs.getBoolean("night_mode_follow_sys", true)
        set(value) = prefs.edit().putBoolean("night_mode_follow_sys", value).apply()

    override var statsTopLayout: String
        get() = prefs.getString("stats_top_layout", "list") ?: "list"
        set(value) = prefs.edit().putString("stats_top_layout", value).apply()

    override var listWorkingCardModeHidden: Boolean
        get() = BackgroundConfig.isListWorkingCardModeHidden
        set(value) = BackgroundConfig.setListWorkingCardModeHiddenState(value)

    override var homeLayoutStyle: String
        get() = prefs.getString("home_layout_style", APApplication.HOME_LAYOUT_STYLE_DEFAULT)
            ?: APApplication.HOME_LAYOUT_STYLE_DEFAULT
        set(value) = prefs.edit().putString("home_layout_style", value).apply()

    override var language: String
        get() = ThemeLanguage.currentTags()
        set(value) = ThemeLanguage.setTags(value)
}
