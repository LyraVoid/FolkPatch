package me.bmax.apatch.ui.screen.plugin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.OnlineDownloadScaffold
import me.bmax.apatch.ui.component.OnlineModuleCard
import me.bmax.apatch.ui.component.folk.FolkLoadingIndicator
import me.bmax.apatch.ui.component.folk.FolkStateView
import me.bmax.apatch.ui.theme.tokens.FolkDimens
import me.bmax.apatch.ui.viewmodel.OnlinePluginViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(wrappers = [me.bmax.apatch.ui.navigation.NavContainerTransformWrapper::class])
@Composable
fun OnlinePluginScreen(navigator: DestinationsNavigator) {
    val model = viewModel<OnlinePluginViewModel>()
    val snackbar = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(Unit) { if (!model.hasLoaded) model.fetchPlugins() }
    LaunchedEffect(model.notice) {
        model.notice?.let {
            snackbar.showSnackbar(it)
            model.clearNotice()
        }
    }
    OnlineDownloadScaffold(
        title = stringResource(R.string.online_plugin_title),
        query = model.searchQuery,
        onQueryChange = model::onSearchQueryChange,
        onBack = { navigator.popBackStack() },
        searchPlaceholder = stringResource(R.string.plugin_search_hint),
        snackbarHostState = snackbar,
    ) { state, modifier, searching, closeSearch ->
        if (searching) {
            OnlinePluginGrid(model, state, modifier, closeSearch)
        } else {
            val refresh = rememberPullToRefreshState()
            PullToRefreshBox(
                modifier = modifier,
                state = refresh,
                isRefreshing = model.isRefreshing && model.hasLoaded,
                onRefresh = {
                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    model.fetchPlugins()
                },
                indicator = {
                    PullToRefreshDefaults.LoadingIndicator(
                        state = refresh,
                        isRefreshing = model.isRefreshing && model.hasLoaded,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                },
            ) {
                OnlinePluginGrid(model, state, Modifier.fillMaxSize(), closeSearch)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnlinePluginGrid(model: OnlinePluginViewModel, state: LazyGridState, modifier: Modifier, closeSearch: () -> Unit) {
    if (model.isRefreshing && !model.hasLoaded) {
        Box(modifier, contentAlignment = Alignment.Center) {
            FolkLoadingIndicator(text = stringResource(R.string.loading_modules))
        }
        return
    }
    if (model.plugins.isEmpty()) {
        val error = model.errorMessage
        FolkStateView(
            title = error ?: stringResource(if (model.searchQuery.isBlank()) R.string.plugin_store_empty else R.string.plugin_store_no_matches),
            icon = if (error != null) Icons.Outlined.CloudOff else Icons.Outlined.SearchOff,
            modifier = modifier,
        )
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = FolkDimens.Size320),
        state = state,
        modifier = modifier,
        contentPadding = PaddingValues(FolkDimens.Size16),
        horizontalArrangement = Arrangement.spacedBy(FolkDimens.Size12),
        verticalArrangement = Arrangement.spacedBy(FolkDimens.Size12),
    ) {
        items(model.plugins, key = { Triple(it.url, it.name, it.version).toString() }) { plugin ->
            OnlineModuleCard(
                name = plugin.name,
                version = plugin.version,
                description = plugin.description,
                typeLabel = stringResource(R.string.plugin_title),
                versionLabel = stringResource(R.string.apm_version),
                downloadContentDescription = stringResource(R.string.online_plugin_download_start, plugin.name),
                downloading = plugin.url in model.installing,
                onDownload = {
                    closeSearch()
                    model.install(plugin)
                },
            )
        }
    }
}
