package me.bmax.apatch.ui.theme

import org.json.JSONObject

enum class ThemePart {
    MAIN_BACKGROUND,
    PAGE_BACKGROUNDS,
    SURFACES,
    FONT,
    HOME_LAYOUT,
    NAV_ICONS,
    MUSIC,
    SOUND,
    COLORS,
    INTERFACE,
    LANGUAGE,
}

class ThemeSelection(val parts: Set<ThemePart> = ThemePart.entries.toSet()) {
    operator fun contains(part: ThemePart): Boolean = part in parts
    val isEmpty: Boolean get() = parts.isEmpty()

    companion object {
        val All = ThemeSelection()
    }
}

private val mainBackgroundBases = setOf("background", "video_background", "title_image")
private val pageBackgroundBases = setOf(
    "background_home",
    "background_kernel",
    "background_superuser",
    "background_system_module",
    "background_settings",
)

internal fun themePartOf(base: String): ThemePart = when (base) {
    "font" -> ThemePart.FONT
    "home_layout" -> ThemePart.HOME_LAYOUT
    in mainBackgroundBases -> ThemePart.MAIN_BACKGROUND
    in pageBackgroundBases -> ThemePart.PAGE_BACKGROUNDS
    else -> ThemePart.SURFACES
}

internal fun themePartsIn(json: JSONObject, stems: Set<String>, assetBases: Set<String>): Set<ThemePart> = buildSet {
    stems.filter { it in assetBases }.forEach { add(themePartOf(it)) }
    if (json.has("isBackgroundEnabled") || json.has("backgroundOpacity") ||
        json.has("isVideoBackgroundEnabled") || json.has("isAdvancedTitleStyleEnabled")
    ) {
        add(ThemePart.MAIN_BACKGROUND)
    }
    if (json.has("isMultiBackgroundEnabled")) add(ThemePart.PAGE_BACKGROUNDS)
    if (listOf("isGridWorkingCardBackgroundEnabled", "isFocusCardBackgroundEnabled", "isDashboardCardBackgroundEnabled")
            .any(json::has)
    ) add(ThemePart.SURFACES)
    if (json.has("fontMode") || json.has("isFontEnabled")) add(ThemePart.FONT)
    if (json.has("homeLayoutStyle")) add(ThemePart.HOME_LAYOUT)
    if (json.has("navIcons") || json.has("navIconCustomEnabled")) add(ThemePart.NAV_ICONS)
    if (json.has("isMusicEnabled") || json.has("musicFilename")) add(ThemePart.MUSIC)
    if (json.has("isSoundEffectEnabled") || json.has("soundEffectFilename")) add(ThemePart.SOUND)
    if (listOf(
            "customColor",
            ThemeSettingsMapping.KEY_COLOR,
            ThemeSettingsMapping.LEGACY_KEY_COLOR,
            "useSystemDynamicColor",
            "colorGenerationMode",
            "colorStandard",
            "colorStyle",
            "colorContrast",
        ).any(json::has)
    ) {
        add(ThemePart.COLORS)
    }
    if (listOf("nightModeEnabled", "nightModeFollowSys", "statsTopLayout", "isListWorkingCardModeHidden")
            .any(json::has)
    ) {
        add(ThemePart.INTERFACE)
    }
    if (json.has("appLanguage")) add(ThemePart.LANGUAGE)
}

internal fun zipStem(entryName: String): String =
    entryName.substringBefore('.').substringAfterLast('/')
