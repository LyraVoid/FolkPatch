package me.bmax.apatch.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import android.net.Uri
import me.bmax.apatch.ui.component.folk.NavOriginState
import me.bmax.apatch.ui.screen.patches.MODULE_TYPE

val mainTabs: List<Route> = listOf(Route.Home, Route.KPM, Route.SuperUser, Route.APM, Route.Settings)

class Navigator internal constructor(
    private val stacks: Map<Route, NavBackStack<Route>>,
    private val selected: () -> Route,
    private val select: (Route) -> Unit,
    private val origins: NavOriginState?,
    private val readOnly: Boolean = false,
) {
    val tab: Route get() = selected()
    val backStack: List<Route> get() = stacks.getValue(tab)
    val current: Route get() = backStack.last()

    fun navigate(route: Route) {
        if (readOnly) return
        val stack = stacks.getValue(tab)
        if (route in mainTabs) {
            selectTab(route)
        } else if (route !in stack) {
            origins?.commitPending(tab to route)
            stack.add(route)
        } else {
            origins?.clearPending()
        }
    }

    fun selectTab(route: Route, reset: Boolean = false) {
        if (route !in stacks) return
        origins?.clearPending()
        Snapshot.withMutableSnapshot {
            if (reset && route == tab) {
                val stack = stacks.getValue(route)
                stack.subList(1, stack.size).clear()
            }
            select(route)
        }
    }

    fun popBackStack() {
        if (readOnly) return
        val stack = stacks.getValue(tab)
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
        else selectTab(Route.Home)
    }

    /**
     * Opens the install log for one or more module zips. A multi-selection is installed
     * sequentially inside a single log screen instead of a dedicated bulk-install page.
     */
    fun navigateToInstall(
        uris: List<Uri>,
        type: MODULE_TYPE,
        external: Boolean = false,
        finishOnBack: Boolean = false,
    ) {
        val first = uris.firstOrNull() ?: return
        navigate(
            Route.Install(
                uri = first.toString(),
                moduleType = type,
                external = external,
                targetUris = uris.drop(1).map(Uri::toString),
                finishOnBack = finishOnBack,
            )
        )
    }

    internal fun contains(root: Route, route: Route): Boolean = route in stacks.getValue(root)

    @Composable
    internal fun entries(provider: (Route, Route) -> NavEntry<Route>): Map<Route, List<NavEntry<Route>>> {
        val entries = stacks.mapValues { (root, stack) ->
            val saveable = rememberSaveableStateHolderNavEntryDecorator<Route>()
            val models = rememberViewModelStoreNavEntryDecorator<Route>()
            rememberDecoratedNavEntries(stack, listOf(saveable, models)) { provider(root, it) }
        }
        return entries
    }

    companion object {
        internal val ReadOnly = Navigator(mapOf(Route.Home to NavBackStack(Route.Home)), { Route.Home }, {}, null, readOnly = true)
    }
}

@Composable
internal fun rememberNavigator(origins: NavOriginState? = null): Navigator {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val stacks = mainTabs.associateWith { root ->
        rememberSerializable(serializer = NavBackStackSerializer(Route.serializer())) { NavBackStack(root) }
    }
    return remember(stacks, origins) {
        Navigator(stacks, { mainTabs[index] }, { index = mainTabs.indexOf(it) }, origins)
    }
}
