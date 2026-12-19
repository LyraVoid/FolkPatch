package me.bmax.apatch.ui.theme

import org.json.JSONObject
import java.io.File
import java.util.Locale

internal object ThemeValidation {
    fun validate(json: JSONObject, files: Map<String, File>): List<String> {
        val warnings = mutableListOf<String>()
        ThemeSettingsMapping.importDefaults.forEach { (key, value) ->
            if (!json.has(key)) json.put(key, value)
        }

        val booleans = setOf(
            "isBackgroundEnabled", "isDualBackgroundDimEnabled", "isMultiBackgroundEnabled",
            "isFontEnabled", "nightModeEnabled", "nightModeFollowSys", "useSystemDynamicColor",
            "isListWorkingCardModeHidden", "navIconCustomEnabled", "isMusicEnabled",
            "isAutoPlayEnabled", "isLoopingEnabled", "isSoundEffectEnabled",
            "isVideoBackgroundEnabled", "isAdvancedTitleStyleEnabled",
            "isGridWorkingCardBackgroundEnabled", "isGridDualOpacityEnabled",
            "isGridWorkingCardCheckHidden", "isGridWorkingCardTextHidden",
            "isGridWorkingCardModeHidden", "isFocusCardBackgroundEnabled",
            "isFocusCardDualDimEnabled", "isFocusCardDualOpacityEnabled",
            "hasFocusCardKernelBg", "hasFocusCardAppBg", "hasFocusCardDeviceBg",
            "hasFocusCardStorageBg", "isDashboardCardBackgroundEnabled",
            "isDashboardCardDualDimEnabled", "isDashboardCardDualOpacityEnabled",
            "hasDashboardCardBg",
        )
        booleans.filter(json::has).forEach { key ->
            val value = json.opt(key)
            when {
                value is Boolean -> Unit
                value is String && value.equals("true", true) -> json.put(key, true)
                value is String && value.equals("false", true) -> json.put(key, false)
                else -> {
                    json.remove(key)
                    warnings += "$key: invalid boolean; default used"
                }
            }
        }

        val numbers = mapOf(
            "backgroundOpacity" to 0.0..1.0,
            "backgroundBlur" to 0.0..100.0,
            "backgroundDim" to 0.0..1.0,
            "backgroundDayDim" to 0.0..1.0,
            "backgroundNightDim" to 0.0..1.0,
            "musicVolume" to 0.0..1.0,
            "videoVolume" to 0.0..1.0,
            "titleImageDayOpacity" to 0.0..1.0,
            "titleImageNightOpacity" to 0.0..1.0,
            "titleImageDim" to 0.0..1.0,
            "titleImageOffsetX" to -2.0..2.0,
            "gridWorkingCardBackgroundOpacity" to 0.0..1.0,
            "gridWorkingCardBackgroundDayOpacity" to 0.0..1.0,
            "gridWorkingCardBackgroundNightOpacity" to 0.0..1.0,
            "gridWorkingCardBackgroundDim" to 0.0..1.0,
            "focusCardBgDim" to 0.0..1.0,
            "focusCardBgDayDim" to 0.0..1.0,
            "focusCardBgNightDim" to 0.0..1.0,
            "focusCardBgOpacity" to 0.0..1.0,
            "focusCardBgDayOpacity" to 0.0..1.0,
            "focusCardBgNightOpacity" to 0.0..1.0,
            "dashboardCardBgDim" to 0.0..1.0,
            "dashboardCardBgDayDim" to 0.0..1.0,
            "dashboardCardBgNightDim" to 0.0..1.0,
            "dashboardCardBgOpacity" to 0.0..1.0,
            "dashboardCardBgDayOpacity" to 0.0..1.0,
            "dashboardCardBgNightOpacity" to 0.0..1.0,
            ThemeSettingsMapping.KEY_COLOR to Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble(),
            ThemeSettingsMapping.LEGACY_KEY_COLOR to Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble(),
            ThemeSettingsMapping.OLD_LEGACY_KEY_COLOR to Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble(),
        )
        numbers.filterKeys(json::has).forEach { (key, range) ->
            val value = json.optDouble(key, Double.NaN)
            if (!value.isFinite()) {
                json.remove(key)
                warnings += "$key: invalid number; default used"
            } else {
                val normalized = value.coerceIn(range.start, range.endInclusive)
                json.put(
                    key,
                    if (key in setOf(
                            ThemeSettingsMapping.KEY_COLOR,
                            ThemeSettingsMapping.LEGACY_KEY_COLOR,
                            ThemeSettingsMapping.OLD_LEGACY_KEY_COLOR,
                        )
                    ) {
                        normalized.toInt()
                    } else {
                        normalized
                    },
                )
                if (normalized != value) warnings += "$key: adjusted to supported range"
            }
        }

        val enums = mapOf(
            "customColor" to ThemeSettingsMapping.colors.keys,
            "colorGenerationMode" to setOf("classic", "custom"),
            "colorStandard" to setOf("MD3_2021", "M3E_2025"),
            "colorStyle" to ThemeSettingsMapping.styles.keys,
            "colorContrast" to setOf("STANDARD", "MEDIUM", "HIGH"),
            "statsTopLayout" to setOf("list", "grid"),
            "fontMode" to setOf("app", "system", "custom"),
            "homeLayoutStyle" to setOf(
                "kernelsu", "circle", "focus", "dashboard_ui", "stats", "default", "sign",
            ),
            "soundEffectScope" to setOf("global", "bottom_bar"),
        )
        enums.filterKeys(json::has).forEach { (key, values) ->
            val value = json.optString(key)
            if (value !in values) {
                warnings += "$key=$value: unsupported; current setting retained"
                json.remove(key)
            }
        }

        listOf("meta_name", "meta_type", "meta_author", "meta_description", "appLanguage")
            .filter(json::has)
            .forEach { json.put(it, json.optString(it)) }
        if (json.has("appLanguage")) {
            val tags = json.getString("appLanguage")
            val valid = tags.isEmpty() || tags.split(',').all { tag ->
                runCatching { Locale.Builder().setLanguageTag(tag).build() }.isSuccess
            }
            if (!valid) {
                json.remove("appLanguage")
                warnings += "Invalid appLanguage; current language retained"
            }
        }

        fun stem(name: String) = name.substringBefore('.')
        files.keys.groupBy(::stem).filterValues { it.size > 1 }.keys.forEach {
            warnings += "Multiple resources for $it; format priority used"
        }
        fun requireAsset(enabled: String, base: String) {
            if (json.optBoolean(enabled) && ThemeResourcePolicy.select(base, files) == null) {
                warnings += "$enabled: $base is missing; resource fallback used"
            }
        }
        if (json.optBoolean("isBackgroundEnabled") && !json.optBoolean("isVideoBackgroundEnabled")) {
            val bases = if (json.optBoolean("isMultiBackgroundEnabled")) pageWallpaperSlots.values else listOf("background")
            if (bases.none { ThemeResourcePolicy.select(it, files) != null }) {
                warnings += "Wallpaper image is missing; resource fallback used"
            }
        }
        requireAsset("isVideoBackgroundEnabled", "video_background")
        requireAsset("isAdvancedTitleStyleEnabled", "title_image")
        requireAsset("isGridWorkingCardBackgroundEnabled", "grid_working_card_background")
        if ((json.optString("fontMode") == "custom" || json.optBoolean("isFontEnabled")) &&
            ThemeResourcePolicy.select("font", files) == null
        ) {
            warnings += "Custom font is missing; the app font is used"
        }
        listOf("isMusicEnabled" to "musicFilename", "isSoundEffectEnabled" to "soundEffectFilename")
            .forEach { (enabled, key) ->
                if (json.has(key)) json.put(key, json.optString(key))
                if (json.optBoolean(enabled) && !files.containsKey(json.optString(key))) {
                    warnings += "$key resource is missing; no audio file installed"
                }
            }
        val icons = json.optJSONObject("navIcons")
        if (icons != null) {
            icons.keys().forEach { key ->
                if (!files.containsKey(icons.optString(key))) {
                    warnings += "Missing navigation icon: $key; current icon retained"
                }
            }
        }
        if (json.has("navIcons") && icons == null) {
            json.remove("navIcons")
            warnings += "Invalid navIcons; current icons retained"
        }
        return warnings
    }
}
