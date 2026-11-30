package me.bmax.apatch.ui.theme

import androidx.compose.runtime.Composable
import org.json.JSONObject
import java.io.File

internal data class DayNightValue(
    val single: Float,
    val dual: Boolean,
    val day: Float,
    val night: Float,
) {
    fun resolve(dark: Boolean): Float = if (!dual) single else if (dark) night else day
}

internal fun JSONObject.dayNightValue(
    key: String,
    dualKey: String,
    dayKey: String,
    nightKey: String,
    default: Double,
    dualDefault: Boolean = false,
    dayDefault: Double = default,
    nightDefault: Double = default,
) = DayNightValue(
    optDouble(key, default).toFloat(),
    optBoolean(dualKey, dualDefault),
    optDouble(dayKey, dayDefault).toFloat(),
    optDouble(nightKey, nightDefault).toFloat(),
)

internal data class SurfaceMedia(val uri: String?, val opacity: Float, val dim: Float, val enabled: Boolean = uri != null)

internal data class GridSurface(
    val media: SurfaceMedia,
    val hideCheck: Boolean,
    val hideText: Boolean,
    val hideMode: Boolean,
)

internal data class ThemeSurfaces(
    val grid: GridSurface,
    val dashboard: SurfaceMedia,
    val focusEnabled: Boolean,
    val focus: Map<String, SurfaceMedia>,
)

internal val focusBackgroundSlots = mapOf(
    BackgroundConfig.FOCUS_CARD_KERNEL to ("focus_card_kernel_bg" to "hasFocusCardKernelBg"),
    BackgroundConfig.FOCUS_CARD_APP to ("focus_card_app_bg" to "hasFocusCardAppBg"),
    BackgroundConfig.FOCUS_CARD_DEVICE to ("focus_card_device_bg" to "hasFocusCardDeviceBg"),
    BackgroundConfig.FOCUS_CARD_STORAGE to ("focus_card_storage_bg" to "hasFocusCardStorageBg"),
)

internal fun JSONObject.gridOpacity() = dayNightValue(
    "gridWorkingCardBackgroundOpacity", "isGridDualOpacityEnabled",
    "gridWorkingCardBackgroundDayOpacity", "gridWorkingCardBackgroundNightOpacity", 1.0,
)

internal fun JSONObject.focusOpacity() = dayNightValue(
    "focusCardBgOpacity", "isFocusCardDualOpacityEnabled",
    "focusCardBgDayOpacity", "focusCardBgNightOpacity", 1.0,
)

internal fun JSONObject.focusDim() = dayNightValue(
    "focusCardBgDim", "isFocusCardDualDimEnabled", "focusCardBgDayDim", "focusCardBgNightDim", 0.3,
)

internal fun JSONObject.dashboardOpacity() = dayNightValue(
    "dashboardCardBgOpacity", "isDashboardCardDualOpacityEnabled",
    "dashboardCardBgDayOpacity", "dashboardCardBgNightOpacity", 1.0, dualDefault = true,
)

internal fun JSONObject.dashboardDim() = dayNightValue(
    "dashboardCardBgDim", "isDashboardCardDualDimEnabled", "dashboardCardBgDayDim", "dashboardCardBgNightDim",
    0.3, dualDefault = true, dayDefault = 0.15, nightDefault = 0.5,
)

internal fun <T> themePartValue(selection: ThemeSelection, part: ThemePart, current: () -> T, imported: () -> T): T =
    if (part in selection) imported() else current()

internal fun resolveThemeSurfaces(
    json: JSONObject,
    files: Map<String, File>,
    selection: ThemeSelection,
    dark: Boolean,
    currentGridUri: String?,
    current: () -> ThemeSurfaces,
    fileUri: (File) -> String,
): ThemeSurfaces = themePartValue(selection, ThemePart.SURFACES, current) {
    fun asset(base: String) = ThemeResourcePolicy.select(base, files)?.let(fileUri)
    val gridUri = if (json.optBoolean("isGridWorkingCardBackgroundEnabled")) {
        asset("grid_working_card_background") ?: currentGridUri
    } else null
    val focusUris = focusBackgroundSlots.mapValues { (_, slot) ->
        asset(slot.first).takeIf { json.optBoolean(slot.second) }
    }
    val focusEnabled = json.optBoolean("isFocusCardBackgroundEnabled", focusUris.values.any { it != null })
    val focusOpacity = json.focusOpacity().resolve(dark)
    val focusDim = json.focusDim().resolve(dark)
    ThemeSurfaces(
        grid = GridSurface(
            SurfaceMedia(gridUri, json.gridOpacity().resolve(dark), json.optDouble("gridWorkingCardBackgroundDim", 0.3).toFloat()),
            hideCheck = json.optBoolean("isGridWorkingCardCheckHidden"),
            hideText = json.optBoolean("isGridWorkingCardTextHidden"),
            hideMode = json.optBoolean("isGridWorkingCardModeHidden"),
        ),
        dashboard = SurfaceMedia(
            asset("dashboard_card_bg").takeIf { json.optBoolean("isDashboardCardBackgroundEnabled") && json.optBoolean("hasDashboardCardBg") },
            json.dashboardOpacity().resolve(dark),
            json.dashboardDim().resolve(dark),
            json.optBoolean("isDashboardCardBackgroundEnabled"),
        ),
        focusEnabled = focusEnabled,
        focus = focusUris.mapValues { (_, uri) -> SurfaceMedia(uri.takeIf { focusEnabled }, focusOpacity, focusDim) },
    )
}

internal fun currentGridSurface(dark: Boolean) = GridSurface(
    SurfaceMedia(
        BackgroundConfig.gridWorkingCardBackgroundUri.takeIf { BackgroundConfig.isGridWorkingCardBackgroundEnabled },
        BackgroundConfig.getEffectiveGridBackgroundOpacity(dark),
        BackgroundConfig.gridWorkingCardBackgroundDim,
    ),
    BackgroundConfig.isGridWorkingCardCheckHidden,
    BackgroundConfig.isGridWorkingCardTextHidden,
    BackgroundConfig.isGridWorkingCardModeHidden,
)

internal fun currentDashboardSurface(dark: Boolean) = SurfaceMedia(
    BackgroundConfig.dashboardCardBgUri.takeIf { BackgroundConfig.isDashboardCardBackgroundEnabled },
    BackgroundConfig.getEffectiveDashboardCardBgOpacity(dark),
    BackgroundConfig.getEffectiveDashboardCardBgDim(dark),
    BackgroundConfig.isDashboardCardBackgroundEnabled,
)

internal fun currentFocusSurface(cardId: String?, dark: Boolean) = SurfaceMedia(
    cardId?.let(BackgroundConfig::getFocusCardBgUri).takeIf { BackgroundConfig.isFocusCardBackgroundEnabled },
    BackgroundConfig.getEffectiveFocusCardBgOpacity(dark),
    BackgroundConfig.getEffectiveFocusCardBgDim(dark),
)

@Composable
internal fun gridSurface(): GridSurface = LocalThemePreviewSnapshot.current?.surfaces?.grid
    ?: currentGridSurface(LocalThemeDark.current)

@Composable
internal fun dashboardSurface(): SurfaceMedia = LocalThemePreviewSnapshot.current?.surfaces?.dashboard
    ?: currentDashboardSurface(LocalThemeDark.current)

@Composable
internal fun focusSurface(cardId: String?): SurfaceMedia =
    LocalThemePreviewSnapshot.current?.surfaces?.focus?.get(cardId) ?: currentFocusSurface(cardId, LocalThemeDark.current)

@Composable
internal fun focusSurfacesEnabled(): Boolean = LocalThemePreviewSnapshot.current?.surfaces?.focusEnabled
    ?: BackgroundConfig.isFocusCardBackgroundEnabled

@Composable
internal fun listWorkingCardModeHidden(): Boolean = LocalThemePreviewSnapshot.current?.listWorkingCardModeHidden
    ?: BackgroundConfig.isListWorkingCardModeHidden
