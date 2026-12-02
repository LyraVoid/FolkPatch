package me.bmax.apatch.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animate
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import me.bmax.apatch.ui.component.folk.NavOriginState

internal val LocalActiveTab = staticCompositionLocalOf { true }

@Composable
internal fun AppNavDisplay(
    navigator: Navigator,
    modifier: Modifier,
    useRail: Boolean,
    wallpaperActive: Boolean,
    origins: NavOriginState? = null,
    backToHome: Boolean = true,
    pagerTabs: List<Route>? = null,
    onBack: () -> Unit = navigator::popBackStack,
    content: (@Composable (Route) -> Unit)? = null,
) {
    val provider = remember(navigator, content) {
        { root: Route, route: Route ->
            NavEntry(route, contentKey = "$root/$route", metadata = mapOf("route" to route, "origin" to (root to route))) {
                if (content != null) content(route)
                else NavContainerTransformEntry(root, route, navigator) { RouteContent(route, navigator) }
            }
        }
    }
    val decorated = navigator.entries(provider)
    val active = decorated.getValue(navigator.tab)
    val latestTabs by rememberUpdatedState(pagerTabs)
    val latestDecorated by rememberUpdatedState(decorated)
    val latestUseRail by rememberUpdatedState(useRail)
    val pagerEntry = remember(navigator) {
        NavEntry<Route>(Route.Home, contentKey = "main-tabs", metadata = mapOf("route" to Route.Home)) {
            MainTabPager(navigator, checkNotNull(latestTabs), useRail = latestUseRail) { tab ->
                CompositionLocalProvider(LocalActiveTab provides (navigator.current == tab)) {
                    latestDecorated.getValue(tab).first().Content()
                }
            }
        }
    }
    val entries = when {
        pagerTabs != null -> listOf(pagerEntry) + active.drop(1)
        backToHome && navigator.tab != Route.Home -> decorated.getValue(Route.Home).take(1) + active
        else -> active
    }
    if (pagerTabs != null) {
        NavigationBackHandler(
            state = rememberNavigationEventState(NavigationEventInfo.None),
            isBackEnabled = backToHome && active.size == 1 && navigator.tab != Route.Home,
            onBackCompleted = onBack,
        )
    }
    val pop = { from: Route?, to: Route?, origin: Any? ->
        when {
            from != to && from in mainTabs && to in mainTabs ->
                tabTransition(mainTabs.indexOf(from), mainTabs.indexOf(to), useRail)
            shouldUseContainerTransform(wallpaperActive, origins?.hasOrigin(origin) == true) ->
                EnterTransition.None togetherWith fadeOut(tween(280), targetAlpha = 0.999f)
            else -> {
                val enter = when {
                    to !in mainTabs -> fadeIn(tween(340))
                    else -> slideInHorizontally(initialOffsetX = { -it / 4 }) + fadeIn()
                }
                val exit = if (from in mainTabs) fadeOut(tween(340)) else scaleOut(targetScale = 0.9f) + fadeOut()
                enter togetherWith exit
            }
        }
    }
    NavDisplay(
        entries = entries,
        modifier = modifier,
        contentAlignment = Alignment.TopCenter,
        onBack = onBack,
        transitionSpec = {
            val from = initialState.entries.last().metadata["route"] as Route
            val to = targetState.entries.last().metadata["route"] as Route
            when {
                from != to && from in mainTabs && to in mainTabs ->
                    tabTransition(mainTabs.indexOf(from), mainTabs.indexOf(to), useRail)
                shouldUseContainerTransform(wallpaperActive, origins?.hasOrigin(targetState.entries.last().metadata["origin"]) == true) ->
                    EnterTransition.None togetherWith fadeOut(tween(300), targetAlpha = 0.999f)
                to in mainTabs -> fadeIn(tween(340)) togetherWith fadeOut(tween(340))
                else -> slideInHorizontally(initialOffsetX = { it }) togetherWith
                    if (from in mainTabs) slideOutHorizontally(targetOffsetX = { -it / 4 }) + fadeOut()
                    else fadeOut(tween(340))
            }
        },
        popTransitionSpec = {
            pop(initialState.entries.last().metadata["route"] as Route, targetState.entries.last().metadata["route"] as Route,
                initialState.entries.last().metadata["origin"])
        },
        predictivePopTransitionSpec = {
            pop(initialState.entries.last().metadata["route"] as Route, targetState.entries.last().metadata["route"] as Route,
                initialState.entries.last().metadata["origin"])
        },
    )
}

@Composable
private fun MainTabPager(navigator: Navigator, tabs: List<Route>, useRail: Boolean, page: @Composable (Route) -> Unit) {
    val selected = tabs.indexOf(navigator.tab).coerceAtLeast(0)
    androidx.compose.runtime.key(tabs) {
        val state = rememberPagerState(initialPage = selected, pageCount = { tabs.size })
        LaunchedEffect(state, selected) {
            state.scrollAcrossTabs(selected)
        }
        if (useRail) {
            VerticalPager(state, modifier = Modifier.fillMaxSize(), userScrollEnabled = false, key = { tabs[it].toString() }) {
                page(tabs[it])
            }
        } else {
            HorizontalPager(state, modifier = Modifier.fillMaxSize(), userScrollEnabled = false, key = { tabs[it].toString() }) {
                page(tabs[it])
            }
        }
    }
}

private suspend fun PagerState.scrollAcrossTabs(target: Int) {
    val layout = layoutInfo
    val stride = layout.pageSize + layout.pageSpacing
    val distance = (target - currentPage - currentPageOffsetFraction) * stride
    if (stride == 0) {
        scrollToPage(target)
    } else if (distance != 0f) {
        scroll {
            var consumed = 0f
            animate(0f, distance, animationSpec = tween(340 + 65 * kotlin.math.abs(target - currentPage))) { value, _ ->
                consumed += scrollBy(value - consumed)
            }
        }
        scrollToPage(target)
    }
}

private fun tabTransition(from: Int, to: Int, useRail: Boolean): androidx.compose.animation.ContentTransform {
    val direction = if (to > from) 1 else -1
    val spec = tween<androidx.compose.ui.unit.IntOffset>(340)
    return if (useRail) {
        slideInVertically(spec) { it * direction } togetherWith slideOutVertically(spec) { -it * direction }
    } else {
        slideInHorizontally(spec) { it * direction } togetherWith slideOutHorizontally(spec) { -it * direction }
    }
}
