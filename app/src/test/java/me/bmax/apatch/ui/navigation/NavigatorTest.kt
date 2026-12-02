package me.bmax.apatch.ui.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import kotlinx.serialization.json.Json
import me.bmax.apatch.ui.screen.patches.MODULE_TYPE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NavigatorTest {
    @Test
    fun backReturnsToParentThenHomeAndRailReselectionClearsOnlyItsOwnDetails() {
        var tab: Route = Route.Home
        val stacks = mainTabs.associateWith { NavBackStack(it) }
        val navigator = Navigator(stacks, { tab }, { tab = it }, null)
        navigator.selectTab(Route.Settings)
        navigator.navigate(Route.Appearance("font"))
        navigator.navigate(Route.Appearance(section = "background"))
        navigator.navigate(Route.Appearance(section = "background"))
        assertEquals(3, navigator.backStack.size)
        navigator.popBackStack()
        assertEquals(Route.Appearance("font"), navigator.current)
        navigator.selectTab(Route.Home)
        navigator.selectTab(Route.Settings)
        assertEquals(Route.Appearance("font"), navigator.current)
        navigator.selectTab(Route.Settings, reset = true)
        assertEquals(Route.Settings, navigator.current)
        navigator.popBackStack()
        navigator.popBackStack()
        assertEquals(listOf(Route.Home), navigator.backStack.toList())
    }

    @Test
    fun closedSerializerPreservesParameterizedEntriesAndBatchOrder() {
        val stack = NavBackStack<Route>(
            Route.APM,
            Route.BulkInstall(listOf("content://example/z", "content://example/a")),
            Route.Install("content://example/z", MODULE_TYPE.APM, true, listOf("content://example/a"), true),
        )
        val serializer = NavBackStackSerializer(Route.serializer())
        val saved = Json.encodeToString(serializer, stack)
        assertEquals(stack.toList(), Json.decodeFromString(serializer, saved).toList())
    }

    @Test
    fun debugCanOpenOldNamedPagesButCannotInventRequiredArguments() {
        assertEquals(Route.Appearance(), debugRoute("appearance_settings_screen"))
        assertEquals(Route.SuiPermissions, debugRoute("sui_permissions_screen"))
        assertNull(debugRoute("execute_a_p_m_action_screen"))
        assertNull(debugRoute("install_screen"))
    }
}
