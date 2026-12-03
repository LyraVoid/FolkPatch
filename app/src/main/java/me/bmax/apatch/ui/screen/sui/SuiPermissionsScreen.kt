package me.bmax.apatch.ui.screen.sui

import me.bmax.apatch.ui.theme.tokens.FolkDimens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.bmax.apatch.ui.navigation.Navigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import me.bmax.apatch.sui.SuiAdbRootMode
import me.bmax.apatch.sui.SuiApp
import me.bmax.apatch.sui.SuiMode
import me.bmax.apatch.sui.SuiPermissionHost
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedPreferenceItem
import me.bmax.apatch.ui.component.splicedLazyColumnGroup
import me.bmax.apatch.ui.component.folk.FolkScaffold
import me.bmax.apatch.ui.component.folk.TopBarBackButton
import me.bmax.apatch.ui.viewmodel.SuiNotice
import me.bmax.apatch.ui.viewmodel.SuiPermissionsUiState
import me.bmax.apatch.ui.viewmodel.SuiPermissionsViewModel
import me.bmax.apatch.util.ui.LocalSnackbarHost

@Immutable
internal data class SuiPermissionsActions(
    val onBack: () -> Unit,
    val onRefresh: () -> Unit,
    val onSearchTextChange: (String) -> Unit,
    val onClearSearch: () -> Unit,
    val onToggleShowOnlyShizukuApps: () -> Unit,
    val onToggleLegacyBinderCompat: () -> Unit,
    val onToggleKsuNoEscape: () -> Unit,
    val onSetAdbRootMode: (SuiAdbRootMode) -> Unit,
    val onSetDefaultMode: (SuiMode) -> Unit,
    val onOpenDefaultMode: () -> Unit,
    val onOpenApp: (SuiApp) -> Unit,
    val onEnableNotifications: () -> Unit,
)

@Composable
fun SuiPermissionsScreen(navigator: Navigator) {
    val viewModel = viewModel<SuiPermissionsViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var notificationsEnabled by remember { mutableStateOf(SuiPermissionHost.notificationsEnabled(context)) }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> notificationsEnabled = granted }
    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var editing by remember { mutableStateOf<SuiApp?>(null) }
    var editingDefault by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { SuiPermissionHost.register() }
        // Without this grant a request arriving in the background is silent.
        if (!notificationsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotifications()
        }
    }

    LaunchedEffect(uiState.notice) {
        when (uiState.notice) {
            SuiNotice.REBOOT_REQUIRED -> {
                Toast.makeText(context, R.string.sui_reboot_required, Toast.LENGTH_SHORT).show()
                viewModel.consumeNotice()
            }

            null -> Unit
        }
    }

    val actions = SuiPermissionsActions(
        onBack = { navigator.popBackStack() },
        onRefresh = { viewModel.load(refresh = true) },
        onSearchTextChange = viewModel::setSearch,
        onClearSearch = { viewModel.setSearch("") },
        onToggleShowOnlyShizukuApps = {
            viewModel.setShowOnlyShizukuApps(!uiState.showOnlyShizukuApps)
        },
        onToggleLegacyBinderCompat = { viewModel.setLegacyBinderCompat(!uiState.legacyBinderCompat) },
        onToggleKsuNoEscape = { viewModel.setKsuNoEscape(!uiState.ksuNoEscape) },
        onSetAdbRootMode = viewModel::setAdbRootMode,
        onSetDefaultMode = viewModel::setDefaultMode,
        onOpenDefaultMode = { editingDefault = true },
        onOpenApp = { editing = it },
        onEnableNotifications = requestNotifications,
    )

    SuiPermissionsMaterial(
        uiState = uiState,
        actions = actions,
        notificationsEnabled = notificationsEnabled,
    )

    editing?.let { app ->
        SuiModeDialog(
            title = app.label,
            current = app.suiMode,
            labelOf = { it.labelRes },
            onConfirm = { viewModel.setMode(app, it) },
            onDismiss = { editing = null },
        )
    }

    if (editingDefault) {
        SuiModeDialog(
            title = stringResource(R.string.sui_batch_unconfigured),
            current = uiState.defaultMode,
            labelOf = { it.defaultLabelRes },
            onConfirm = viewModel::setDefaultMode,
            onDismiss = { editingDefault = false },
        )
    }
}

/** The Sui permission list, built from the same material pieces as the superuser page. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuiPermissionsMaterial(
    uiState: SuiPermissionsUiState,
    actions: SuiPermissionsActions,
    notificationsEnabled: Boolean,
) {
    val listState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val pullToRefreshState = rememberPullToRefreshState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = LocalSnackbarHost.current
    val statusMessage = when {
        uiState.error != null -> suiErrorText(uiState.error)
        uiState.loading -> stringResource(R.string.sui_permissions_loading)
        uiState.visible.isEmpty() -> stringResource(R.string.sui_permissions_empty)
        else -> null
    }

    val appSearchContent: @Composable BoxScope.(Dp, () -> Unit) -> Unit = { bottomPadding, closeSearch ->
        SuiAppSearchList(
            apps = uiState.searchResults,
            listState = searchListState,
            bottomPadding = bottomPadding,
            enabled = !uiState.busy,
            onOpenApp = {
                closeSearch()
                actions.onOpenApp(it)
            },
        )
    }

    FolkScaffold(
        snackbarHostState = snackbarHostState,
        addBottomClearance = false,
        topBar = {
            SearchAppBar(
                largeTitle = true,
                topSearch = true,
                scrollBehavior = scrollBehavior,
                snackbarHostState = snackbarHostState,
                title = { Text(stringResource(R.string.sui_api_title)) },
                searchText = uiState.search,
                onSearchTextChange = actions.onSearchTextChange,
                onClearClick = actions.onClearSearch,
                searchPlaceholder = stringResource(R.string.sui_permissions_search),
                navigationIcon = { TopBarBackButton(onClick = actions.onBack) },
                actions = { SuiPermissionsMenu(uiState, actions) },
                defaultContent = appSearchContent,
                searchContent = appSearchContent,
            )
        },
    ) { innerPadding ->
        PullToRefreshBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            isRefreshing = uiState.refreshing,
            onRefresh = {
                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                actions.onRefresh()
            },
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    modifier = Modifier.align(Alignment.TopCenter),
                    isRefreshing = uiState.refreshing,
                    state = pullToRefreshState,
                )
            },
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                verticalArrangement = Arrangement.Top,
                contentPadding = PaddingValues(bottom = FolkDimens.Size16),
            ) {
                item(key = "sui_summary") {
                    SegmentedColumn {
                        item(key = "sui_default") {
                            SegmentedPreferenceItem(
                                icon = Icons.Filled.AdminPanelSettings,
                                title = stringResource(R.string.sui_default_mode),
                                summary = stringResource(R.string.sui_default_mode_summary),
                                onClick = actions.onOpenDefaultMode,
                                trailing = {
                                    SuiModeTag(uiState.defaultMode, uiState.defaultMode.defaultLabelRes)
                                },
                            )
                        }
                        item(key = "sui_hidden") {
                            SegmentedPreferenceItem(
                                icon = Icons.Filled.VisibilityOff,
                                title = stringResource(R.string.sui_hidden_count),
                                summary = uiState.hiddenCount?.toString()
                                    ?: stringResource(R.string.sui_management_unavailable),
                            )
                        }
                        item(key = "sui_notifications", visible = !notificationsEnabled) {
                            SegmentedPreferenceItem(
                                icon = Icons.Filled.NotificationsOff,
                                title = stringResource(R.string.sui_notifications_off),
                                summary = stringResource(R.string.sui_notifications_off_summary),
                                onClick = actions.onEnableNotifications,
                            )
                        }
                    }
                }

                if (statusMessage != null) {
                    item(key = "sui_message_gap") {
                        Spacer(Modifier.height(FolkDimens.Size2))
                    }
                    item(key = "sui_message") {
                        SegmentedColumn {
                            item {
                                SegmentedPreferenceItem(
                                    icon = Icons.Filled.Warning,
                                    title = statusMessage,
                                )
                            }
                        }
                    }
                }

                if (uiState.visible.isNotEmpty()) {
                    item(key = "sui_apps_gap") {
                        Spacer(Modifier.height(FolkDimens.Size2))
                    }
                    splicedLazyColumnGroup(
                        items = uiState.visible,
                        key = { _, app -> app.uid },
                        contentType = { _, _ -> "SuiApp" },
                    ) { _, app ->
                        SuiAppItem(
                            app = app,
                            enabled = !uiState.busy,
                            onClick = { actions.onOpenApp(app) },
                        )
                    }
                }
            }
        }
    }
}

/** The Sui channel reports its own failures as codes; anything else is shown as it arrived. */
@Composable
private fun suiErrorText(message: String): String = when {
    message == "sui_bridge_unavailable" -> stringResource(R.string.sui_error_bridge)
    message.startsWith("sui_no_") -> stringResource(R.string.sui_error_no_value)
    message == "sui_setting_rejected" -> stringResource(R.string.sui_error_rejected)
    else -> message
}

/** Sui's own overflow menu, minus the entries that only open its project pages. */
