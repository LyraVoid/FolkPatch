package me.bmax.apatch.ui.theme

import me.bmax.apatch.ui.navigation.Route

import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperRouteTest {
    @Test
    fun settingsChildUsesSettingsWallpaper() {
        assertEquals(
            Route.Settings,
            wallpaperRouteFor(
                backStack = listOf(
                    Route.Home,
                    Route.Settings,
                    Route.Appearance(),
                ),
                fallbackRoute = Route.Home,
            ),
        )
    }

    @Test
    fun unmappedChildInheritsNearestParent() {
        assertEquals(
            Route.Settings,
            wallpaperRouteFor(
                backStack = listOf(
                    Route.Home,
                    Route.Settings,
                    Route.Install("content://example/module.zip", me.bmax.apatch.ui.screen.patches.MODULE_TYPE.APM),
                ),
                fallbackRoute = Route.Home,
            ),
        )
    }

    @Test
    fun routeWithItsOwnSectionOverridesVisibleParent() {
        assertEquals(
            Route.SuperUser,
            wallpaperRouteFor(
                backStack = listOf(Route.Home, Route.SuAuditLog),
                fallbackRoute = Route.Home,
            ),
        )
        assertEquals(
            Route.APM,
            wallpaperRouteFor(
                backStack = listOf(
                    Route.Home,
                    Route.RepoModuleDetail("example"),
                ),
                fallbackRoute = Route.Home,
            ),
        )
    }

    @Test
    fun pluginChildrenStayWithSettingsBecauseFolkPatchHasNoPluginWallpaperSlot() {
        assertEquals(
            Route.Settings,
            wallpaperRouteFor(
                backStack = listOf(Route.OnlinePlugin),
                fallbackRoute = Route.Home,
            ),
        )
    }

    @Test
    fun fallbackIsUsedWhenNoRouteOwnsAWallpaper() {
        assertEquals(
            Route.Home,
            wallpaperRouteFor(
                backStack = listOf(Route.Install("content://example/module.zip", me.bmax.apatch.ui.screen.patches.MODULE_TYPE.APM)),
                fallbackRoute = Route.Home,
            ),
        )
    }
}
