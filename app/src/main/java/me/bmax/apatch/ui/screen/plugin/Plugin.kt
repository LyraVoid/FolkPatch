package me.bmax.apatch.ui.screen.plugin

import me.bmax.apatch.ui.theme.tokens.FolkDimens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.OnlinePluginScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.flow.collectLatest
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.LayoutVariant
import me.bmax.apatch.ui.LocalLayoutVariant
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.rememberSearchAppBarScrollBehavior
import me.bmax.apatch.ui.component.splicedLazyColumnGroup
import me.bmax.apatch.ui.component.TwoColumnGrid
import me.bmax.apatch.ui.component.folk.FolkScaffold
import me.bmax.apatch.ui.component.folk.navOrigin
import me.bmax.apatch.ui.navigation.LocalBottomBarVisible
import me.bmax.apatch.ui.navigation.LocalIsFloatingNavMode
import me.bmax.apatch.ui.viewmodel.PluginViewModel

@Destination<RootGraph>(wrappers = [me.bmax.apatch.ui.navigation.NavContainerTransformWrapper::class])
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PluginScreen(navigator: DestinationsNavigator) {
    val model: PluginViewModel = viewModel()
    val context = LocalContext.current
    val state by APApplication.apStateLiveData.observeAsState(APApplication.State.UNKNOWN_STATE)
    val ready = state in setOf(APApplication.State.ANDROIDPATCH_INSTALLING, APApplication.State.ANDROIDPATCH_INSTALLED, APApplication.State.ANDROIDPATCH_NEED_UPDATE)
    val snackbar = remember { SnackbarHostState() }
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val searchState = rememberLazyListState()
    var query by rememberSaveable { mutableStateOf("") }
    val m3e = LocalLayoutVariant.current == LayoutVariant.M3E
    val scroll = rememberSearchAppBarScrollBehavior(TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState()))
    val threshold = with(LocalDensity.current) { (FolkDimens.Size96 + FolkDimens.Size4).toPx() }
    var expandedFab by remember { mutableStateOf(true) }
    LaunchedEffect(listState, threshold) {
        var lastIndex = 0
        var lastOffset = 0
        var distance = 0f
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }.collectLatest { (index, offset) ->
            val delta = if (index == lastIndex) (offset - lastOffset).toFloat() else if (index > lastIndex) 100f else -100f
            distance = (distance + delta).coerceIn(-threshold, threshold)
            lastIndex = index
            lastOffset = offset
            if (index == 0) {
                expandedFab = true
                distance = 0f
            } else if (expandedFab && distance >= threshold) {
                expandedFab = false
                distance = 0f
            } else if (!expandedFab && distance <= -threshold) {
                expandedFab = true
                distance = 0f
            }
        }
    }
    LifecycleResumeEffect(ready) {
        if (ready) model.fetchPlugins(false)
        onPauseOrDispose { }
    }
    LaunchedEffect(model.errorMessage) {
        model.errorMessage?.let { snackbar.showSnackbar(it); model.clearError() }
    }
    LaunchedEffect(model.notice) {
        model.notice?.let { snackbar.showSnackbar(context.getString(it)); model.clearNotice() }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { model.install(context, it) }
    }
    val floating = LocalIsFloatingNavMode.current
    val barVisible = LocalBottomBarVisible.current.value
    val landscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val fabOffset by animateDpAsState(
        if (floating && barVisible && !landscape) -FolkDimens.Size88 else FolkDimens.Size0,
        MaterialTheme.motionScheme.defaultSpatialSpec(), label = "pluginFabOffset",
    )
    val results = remember(query, model.plugins) { model.plugins.matching(query) }
    val list: @Composable (LazyListState, Modifier, () -> Unit) -> Unit = { list, modifier, closeSearch ->
        if (!ready) ApdNotInstalled()
        else PluginList(model, results, list, modifier, closeSearch)
    }
    FolkScaffold(
        snackbarHostState = snackbar,
        topBar = {
            SearchAppBar(
                title = { Text(stringResource(R.string.plugin_title)) },
                largeTitle = m3e, topSearch = !m3e, collapsibleSearch = m3e,
                scrollBehavior = if (m3e) scroll else null,
                searchPlaceholder = stringResource(R.string.plugin_search_hint),
                searchText = query, onSearchTextChange = { query = it }, onClearClick = { query = "" },
                onBackClick = { navigator.popBackStack() },
                snackbarHostState = snackbar,
                actions = {
                    IconButton(onClick = { navigator.navigate(OnlinePluginScreenDestination) }, modifier = Modifier.navOrigin(captureBitmap = true)) {
                        Icon(Icons.Outlined.Cloud, stringResource(R.string.online_plugin_title))
                    }
                },
                defaultContent = { bottom, close -> list(searchState, Modifier.fillMaxSize().padding(bottom = bottom), close) },
                searchContent = { bottom, close -> list(searchState, Modifier.fillMaxSize().padding(bottom = bottom), close) },
            )
        },
        floatingActionButton = {
            if (ready) ExtendedFloatingActionButton(
                modifier = Modifier.offset(y = fabOffset),
                expanded = expandedFab,
                onClick = { if (!model.isInstalling) picker.launch("application/zip") },
                icon = { Icon(Icons.Filled.Add, stringResource(R.string.plugin_install)) },
                text = { Text(stringResource(R.string.plugin_install)) },
            )
        },
    ) { padding ->
        val refreshState = rememberPullToRefreshState()
        var scrollAfterRefresh by remember { mutableStateOf(false) }
        LaunchedEffect(model.isRefreshing) {
            if (!model.isRefreshing && scrollAfterRefresh) {
                listState.animateScrollToItem(0)
                scrollAfterRefresh = false
            }
        }
        PullToRefreshBox(
            modifier = Modifier.fillMaxSize().padding(padding),
            state = refreshState,
            isRefreshing = model.isRefreshing,
            onRefresh = {
                if (ready) {
                    haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    scrollAfterRefresh = true
                    model.fetchPlugins()
                }
            },
            indicator = { PullToRefreshDefaults.LoadingIndicator(state = refreshState, isRefreshing = model.isRefreshing, modifier = Modifier.align(Alignment.TopCenter)) },
        ) {
            list(listState, if (m3e) Modifier.fillMaxSize().nestedScroll(scroll.nestedScrollConnection) else Modifier.fillMaxSize(), {})
        }
    }
    PluginConfigSheet(model)
    PluginLogSheet(model)
    PluginUninstallDialog(model)
}

@Composable
private fun PluginList(model: PluginViewModel, plugins: List<PluginViewModel.PluginInfo>, state: LazyListState, modifier: Modifier, closeSearch: () -> Unit) {
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }
    if (plugins.isEmpty() && model.hasLoaded) {
        EmptyPlugins(if (model.plugins.isEmpty()) R.string.plugin_empty else R.string.plugin_store_no_matches, modifier)
        return
    }
    val item: @Composable (PluginViewModel.PluginInfo) -> Unit = { plugin ->
            PluginCard(
                plugin = plugin, pending = plugin.id in model.pending,
                expanded = expandedId == plugin.id,
                onExpandToggle = { expandedId = if (expandedId == plugin.id) null else plugin.id },
                onToggle = { model.toggle(plugin, it) },
                onRun = { model.run(plugin); closeSearch() },
                onConfig = { model.openConfig(plugin); closeSearch() },
                onViewLog = { model.openLog(plugin); closeSearch() },
                onRemove = { model.confirmUninstall = plugin; closeSearch() },
            )
    }
    if (LocalConfiguration.current.screenWidthDp >= 600) {
        TwoColumnGrid(items = plugins, key = { it.id }, modifier = modifier, contentPadding = PaddingValues(start = FolkDimens.Size16, end = FolkDimens.Size16, top = FolkDimens.Size16, bottom = FolkDimens.Size96), itemContent = item)
    } else {
        LazyColumn(state = state, modifier = modifier, contentPadding = PaddingValues(top = FolkDimens.Size8, bottom = FolkDimens.Size96)) {
            if (APApplication.sharedPreferences.getBoolean("spliced_card_group", true)) {
                splicedLazyColumnGroup(items = plugins, key = { _, plugin -> plugin.id }) { _, plugin -> item(plugin) }
            } else {
                items(plugins, key = { it.id }) { plugin ->
                    Box(Modifier.padding(horizontal = FolkDimens.Size16, vertical = FolkDimens.Size8)) { item(plugin) }
                }
            }
        }
    }
}

private fun List<PluginViewModel.PluginInfo>.matching(query: String): List<PluginViewModel.PluginInfo> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return this
    return filter { plugin ->
        plugin.id.contains(trimmed, true) || plugin.name.contains(trimmed, true) ||
            plugin.description.contains(trimmed, true) || plugin.descriptions.values.any { it.contains(trimmed, true) } ||
            plugin.quickAction?.labels?.values?.any { it.contains(trimmed, true) } == true
    }
}
