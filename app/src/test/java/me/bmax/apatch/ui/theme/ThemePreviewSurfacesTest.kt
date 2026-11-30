package me.bmax.apatch.ui.theme

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ThemePreviewSurfacesTest {
    private val files = listOf("grid_working_card_background.jpg", "dashboard_card_bg.webp", "focus_card_kernel_bg.png")
        .associateWith(::File)
    private val selection = ThemeSelection(setOf(ThemePart.SURFACES))

    @Test
    fun selectedSurfacesResolveMediaFlagsOpacityAndDayNightDim() {
        val json = JSONObject()
            .put("isGridWorkingCardBackgroundEnabled", true)
            .put("isGridWorkingCardCheckHidden", true)
            .put("isGridDualOpacityEnabled", true)
            .put("gridWorkingCardBackgroundDayOpacity", 0.7)
            .put("gridWorkingCardBackgroundNightOpacity", 0.8)
            .put("gridWorkingCardBackgroundDim", 0.25)
            .put("hasDashboardCardBg", true)
            .put("isDashboardCardBackgroundEnabled", true)
            .put("dashboardCardBgDayDim", 0.1)
            .put("dashboardCardBgNightDim", 0.5)
            .put("hasFocusCardKernelBg", true)
            .put("isFocusCardDualDimEnabled", true)
            .put("focusCardBgDayDim", 0.2)
            .put("focusCardBgNightDim", 0.4)
            .put("focusCardBgOpacity", 0.6)

        val day = resolveThemeSurfaces(json, files, selection, false, "old-grid", { error("selected") }, File::getPath)
        val night = resolveThemeSurfaces(json, files, selection, true, "old-grid", { error("selected") }, File::getPath)

        assertEquals(SurfaceMedia("grid_working_card_background.jpg", 0.7f, 0.25f), day.grid.media)
        assertEquals(0.8f, night.grid.media.opacity)
        assertTrue(day.grid.hideCheck)
        assertEquals(SurfaceMedia("dashboard_card_bg.webp", 1f, 0.1f), day.dashboard)
        assertEquals(0.5f, night.dashboard.dim)
        assertTrue(night.focusEnabled)
        assertEquals(SurfaceMedia("focus_card_kernel_bg.png", 0.6f, 0.4f), night.focus.getValue("kernel"))
        assertEquals(0.2f, day.focus.getValue("kernel").dim)
        assertNull(day.focus.getValue("app").uri)
    }

    @Test
    fun unselectedSurfacesKeepSavedValuesAndSelectedDisabledSurfacesDoNotLeakThem() {
        val current = ThemeSurfaces(GridSurface(SurfaceMedia("current-grid", 0.9f, 0.1f), false, false, false),
            SurfaceMedia("current-dashboard", 1f, 0f), true, emptyMap())
        val json = JSONObject().put("hasDashboardCardBg", true).put("hasFocusCardKernelBg", true)
            .put("isFocusCardBackgroundEnabled", false)
        val unselected = resolveThemeSurfaces(json, files, ThemeSelection(emptySet()), false,
            current.grid.media.uri, { current }, { error("unselected") })
        val disabled = resolveThemeSurfaces(json, files, selection, false,
            current.grid.media.uri, { current }, File::getPath)

        assertSame(current, unselected)
        assertNull(disabled.grid.media.uri)
        assertNull(disabled.dashboard.uri)
        assertFalse(disabled.focusEnabled)
        assertNull(disabled.focus.getValue("kernel").uri)
    }
}
