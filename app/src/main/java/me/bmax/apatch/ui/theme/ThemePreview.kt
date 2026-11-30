package me.bmax.apatch.ui.theme

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import me.bmax.apatch.APApplication
import me.bmax.apatch.ui.navigation.BottomBarDestination
import me.bmax.apatch.util.BottomBarIconConfig
import org.json.JSONObject
import java.io.File

internal data class ThemePreviewSnapshot(
    val dark: Boolean,
    val colors: JSONObject?,
    val wallpaper: WallpaperAppearance,
    val wallpaperLuminances: Map<String, Float>,
    val title: SurfaceMedia,
    val titleOffsetX: Float,
    val fontFamily: FontFamily,
    val homeLayout: String?,
    val statsTopLayout: String,
    val listWorkingCardModeHidden: Boolean,
    val navIcons: Map<String, String>,
    val surfaces: ThemeSurfaces,
    val musicEnabled: Boolean,
)

internal val LocalThemePreviewSnapshot = staticCompositionLocalOf<ThemePreviewSnapshot?> { null }
internal val LocalThemePreviewBack = staticCompositionLocalOf<(() -> Unit)?> { null }
internal val LocalThemeDark = staticCompositionLocalOf { false }

internal fun themePreviewSnapshot(
    context: Context,
    json: JSONObject,
    files: Map<String, File>,
    selection: ThemeSelection,
    systemDark: Boolean,
): ThemePreviewSnapshot {
    val prefs = APApplication.sharedPreferences
    val interfaceSelected = ThemePart.INTERFACE in selection
    val followSystem = if (interfaceSelected && json.has("nightModeFollowSys")) {
        json.optBoolean("nightModeFollowSys")
    } else prefs.getBoolean("night_mode_follow_sys", false)
    val dark = when {
        followSystem -> systemDark
        interfaceSelected && json.has("nightModeEnabled") -> json.optBoolean("nightModeEnabled")
        else -> prefs.getBoolean("night_mode_enabled", false)
    }
    fun fileUri(file: File) = Uri.fromFile(file).toString()
    fun asset(base: String) = ThemeResourcePolicy.select(base, files)?.let(::fileUri)
    val mainSelected = ThemePart.MAIN_BACKGROUND in selection
    val pagesSelected = ThemePart.PAGE_BACKGROUNDS in selection
    val currentWallpaper = currentWallpaperAppearance()
    val mainUri = if (mainSelected) asset("background").takeIf { json.optBoolean("isBackgroundEnabled") }
        else currentWallpaper.imageUri
    val multi = if (pagesSelected) json.optBoolean("isMultiBackgroundEnabled") else currentWallpaper.multi
    val wallpaper = WallpaperAppearance(
        enabled = if (mainSelected) json.optBoolean("isBackgroundEnabled") else currentWallpaper.enabled,
        imageUri = mainUri,
        multi = multi,
        pages = if (pagesSelected) pageWallpaperSlots.mapNotNull { (route, base) ->
            asset(base)?.takeIf { multi }?.let { route to it }
        }.toMap() else currentWallpaper.pages,
        videoUri = if (mainSelected) {
            if (json.optBoolean("isVideoBackgroundEnabled")) asset("video_background") ?: BackgroundConfig.videoBackgroundUri else null
        } else currentWallpaper.videoUri,
        videoVolume = if (mainSelected) json.optDouble("videoVolume", 0.0).toFloat() else currentWallpaper.videoVolume,
        opacity = if (mainSelected) json.optDouble("backgroundOpacity", 0.5).toFloat() else currentWallpaper.opacity,
        blur = if (mainSelected) json.optDouble("backgroundBlur", 0.2).toFloat() else currentWallpaper.blur,
        dim = if (mainSelected) json.backgroundDim() else currentWallpaper.dim,
    )
    val title = if (mainSelected) SurfaceMedia(
        if (json.optBoolean("isAdvancedTitleStyleEnabled")) asset("title_image") ?: BackgroundConfig.titleImageUri else null,
        json.optDouble(if (dark) "titleImageNightOpacity" else "titleImageDayOpacity", 1.0).toFloat(),
        json.optDouble("titleImageDim", 0.0).toFloat(),
    ) else currentTitleSurface(dark)
    val fontFamily = if (ThemePart.FONT in selection) {
        val file = ThemeResourcePolicy.select("font", files)
        FontConfig.resolveFontFamily(context, themeFontMode(json, file), file)
    } else FontConfig.getFontFamily(context)
    val iconsSelected = ThemePart.NAV_ICONS in selection
    val icons = if (if (iconsSelected) json.optBoolean("navIconCustomEnabled") else BottomBarIconConfig.isEnabled) {
        val iconMap = json.optJSONObject("navIcons")
        BottomBarDestination.entries.mapNotNull { destination ->
            val name = destination.name
            val imported = if (iconsSelected) files[iconMap?.optString(name)]?.let(::fileUri) else null
            (imported ?: BottomBarIconConfig.getCustomIconUri(name))?.let { name to it }
        }.toMap()
    } else emptyMap()
    return ThemePreviewSnapshot(
        dark = dark,
        colors = json.takeIf { ThemePart.COLORS in selection },
        wallpaper = wallpaper,
        wallpaperLuminances = if (wallpaper.enabled) buildMap {
            val routes = pageWallpaperSlots.keys + setOf(null)
            routes.mapNotNull(wallpaper::activeUri).distinct().forEach { uri ->
                val value = BackgroundConfig.wallpaperLuminanceFor(uri)
                    ?: Uri.parse(uri).path?.let { BackgroundManager.computeLuminanceFromFile(File(it)) }
                value?.let { put(uri, it) }
            }
        } else emptyMap(),
        title = title,
        titleOffsetX = if (mainSelected) json.optDouble("titleImageOffsetX", 0.0).toFloat() else BackgroundConfig.titleImageOffsetX,
        fontFamily = fontFamily,
        homeLayout = if (interfaceSelected || ThemePart.HOME_LAYOUT in selection) themeHomeLayout(json) else null,
        statsTopLayout = if (interfaceSelected && json.has("statsTopLayout")) json.optString("statsTopLayout")
            else prefs.getString("stats_top_layout", "list") ?: "list",
        listWorkingCardModeHidden = if (interfaceSelected && json.has("isListWorkingCardModeHidden") || ThemePart.SURFACES in selection) {
            json.optBoolean("isListWorkingCardModeHidden")
        } else BackgroundConfig.isListWorkingCardModeHidden,
        navIcons = icons,
        surfaces = resolveThemeSurfaces(json, files, selection, dark, BackgroundConfig.gridWorkingCardBackgroundUri, current = {
            ThemeSurfaces(
                currentGridSurface(dark), currentDashboardSurface(dark), BackgroundConfig.isFocusCardBackgroundEnabled,
                focusBackgroundSlots.keys.associateWith { currentFocusSurface(it, dark) },
            )
        }, fileUri = ::fileUri),
        musicEnabled = if (ThemePart.MUSIC in selection) {
            json.optBoolean("isMusicEnabled") && files.containsKey(json.optString("musicFilename"))
        } else MusicConfig.isMusicEnabled,
    )
}

internal fun currentTitleSurface(dark: Boolean) = SurfaceMedia(
    BackgroundConfig.titleImageUri.takeIf { BackgroundConfig.isAdvancedTitleStyleEnabled },
    BackgroundConfig.getEffectiveTitleImageOpacity(dark),
    BackgroundConfig.getEffectiveTitleImageDim(dark),
)
