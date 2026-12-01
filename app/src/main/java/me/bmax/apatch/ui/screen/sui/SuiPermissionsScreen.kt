package me.bmax.apatch.ui.screen.sui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CheckableDropdownMenuItem
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuItemShapes
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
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
import me.bmax.apatch.ui.component.SegmentedRadioItem
import me.bmax.apatch.ui.component.splicedLazyColumnGroup
import me.bmax.apatch.ui.component.folk.FolkScaffold
import me.bmax.apatch.ui.component.folk.TopBarBackButton
import me.bmax.apatch.ui.viewmodel.SuiNotice
import me.bmax.apatch.ui.viewmodel.SuiPermissionsUiState
import me.bmax.apatch.ui.viewmodel.SuiPermissionsViewModel
import me.bmax.apatch.util.ui.LocalSnackbarHost

/** The overflow menu holds Sui's own settings; the two choosers open as pages you can leave again. */
private enum class SuiMenuPage { MAIN, DEFAULT_PERMISSION, ADB_ROOT }

private const val MAIN_MENU_ITEM_COUNT = 5

@Immutable
private data class SuiPermissionsActions(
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

@Destination<RootGraph>(wrappers = [me.bmax.apatch.ui.navigation.NavContainerTransformWrapper::class])
@Composable
fun SuiPermissionsScreen(navigator: DestinationsNavigator) {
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
                actions = {
                    var showMenu by remember { mutableStateOf(false) }
                    var page by remember { mutableStateOf(SuiMenuPage.MAIN) }

                    Box {
                        IconButton(
                            onClick = {
                                page = SuiMenuPage.MAIN
                                showMenu = true
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = stringResource(R.string.sui_permissions_filter),
                            )
                        }

                        DropdownMenuPopup(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                        ) {
                            val hapticNow = {
                                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                            }
                            when (page) {
                                SuiMenuPage.MAIN -> SuiMainMenu(
                                    uiState = uiState,
                                    actions = actions,
                                    haptic = hapticNow,
                                    onOpen = { page = it },
                                    onClose = { showMenu = false },
                                )

                                SuiMenuPage.DEFAULT_PERMISSION -> SuiChoiceMenu(
                                    titleRes = R.string.sui_batch_unconfigured,
                                    selectedFlags = uiState.defaultMode.flags,
                                    choices = listOf(
                                        R.string.sui_mode_root to SuiMode.ROOT.flags,
                                        R.string.sui_mode_shell to SuiMode.SHELL.flags,
                                        R.string.sui_mode_deny to SuiMode.DENY.flags,
                                        R.string.sui_mode_hide to SuiMode.HIDDEN.flags,
                                        R.string.sui_mode_ask to SuiMode.DEFAULT.flags,
                                    ),
                                    onBack = { page = SuiMenuPage.MAIN },
                                    onSelect = {
                                        actions.onSetDefaultMode(SuiMode.of(it))
                                        showMenu = false
                                    },
                                )

                                SuiMenuPage.ADB_ROOT -> SuiChoiceMenu(
                                    titleRes = R.string.sui_adb_root,
                                    selectedFlags = uiState.adbRootMode.flags,
                                    choices = listOf(
                                        R.string.sui_adb_root_off to SuiAdbRootMode.OFF.flags,
                                        R.string.sui_adb_root_once to SuiAdbRootMode.ONCE.flags,
                                        R.string.sui_adb_root_always to SuiAdbRootMode.ALWAYS.flags,
                                    ),
                                    onBack = { page = SuiMenuPage.MAIN },
                                    onSelect = {
                                        actions.onSetAdbRootMode(SuiAdbRootMode.of(it))
                                        showMenu = false
                                    },
                                )
                            }
                        }
                    }
                },
                defaultContent = { bottomPadding, closeSearch ->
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
                },
                searchContent = { bottomPadding, closeSearch ->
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
                },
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
                contentPadding = PaddingValues(bottom = 16.dp),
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
                        Spacer(Modifier.height(2.dp))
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
                        Spacer(Modifier.height(2.dp))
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
@Composable
private fun SuiMainMenu(
    uiState: SuiPermissionsUiState,
    actions: SuiPermissionsActions,
    haptic: () -> Unit,
    onOpen: (SuiMenuPage) -> Unit,
    onClose: () -> Unit,
) {
    DropdownMenuGroup(shapes = MenuDefaults.groupShapes()) {
        CheckableDropdownMenuItem(
            text = { Text(stringResource(R.string.sui_filter_shizuku_apps)) },
            checked = uiState.showOnlyShizukuApps,
            checkedLeadingIcon = { CheckIcon() },
            onCheckedChange = {
                haptic()
                actions.onToggleShowOnlyShizukuApps()
                onClose()
            },
            shapes = MenuDefaults.itemShape(index = 0, count = MAIN_MENU_ITEM_COUNT),
        )
        SuiSubmenuEntry(
            labelRes = R.string.sui_batch_unconfigured,
            shapes = MenuDefaults.itemShape(index = 1, count = MAIN_MENU_ITEM_COUNT),
            onClick = {
                haptic()
                onOpen(SuiMenuPage.DEFAULT_PERMISSION)
            },
        )
        CheckableDropdownMenuItem(
            text = { Text(stringResource(R.string.sui_legacy_compat)) },
            checked = uiState.legacyBinderCompat,
            checkedLeadingIcon = { CheckIcon() },
            onCheckedChange = {
                haptic()
                actions.onToggleLegacyBinderCompat()
                onClose()
            },
            shapes = MenuDefaults.itemShape(index = 2, count = MAIN_MENU_ITEM_COUNT),
        )
        CheckableDropdownMenuItem(
            text = { Text(stringResource(R.string.sui_ksu_no_escape)) },
            checked = uiState.ksuNoEscape,
            checkedLeadingIcon = { CheckIcon() },
            onCheckedChange = {
                haptic()
                actions.onToggleKsuNoEscape()
                onClose()
            },
            shapes = MenuDefaults.itemShape(index = 3, count = MAIN_MENU_ITEM_COUNT),
        )
        SuiSubmenuEntry(
            labelRes = R.string.sui_adb_root,
            shapes = MenuDefaults.itemShape(index = 4, count = MAIN_MENU_ITEM_COUNT),
            onClick = {
                haptic()
                onOpen(SuiMenuPage.ADB_ROOT)
            },
        )
    }
}

/** An entry that leads into another page of the menu, marked with a chevron. */
@Composable
private fun SuiSubmenuEntry(
    @StringRes labelRes: Int,
    shapes: MenuItemShapes,
    onClick: () -> Unit,
) {
    SelectableDropdownMenuItem(
        text = { Text(stringResource(labelRes)) },
        selected = false,
        trailingContent = {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        },
        onClick = onClick,
        shapes = shapes,
    )
}

/** A page of choices, with the way back at the top so the menu is never a dead end. */
@Composable
private fun SuiChoiceMenu(
    @StringRes titleRes: Int,
    selectedFlags: Int,
    choices: List<Pair<Int, Int>>,
    onBack: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    val itemCount = choices.size + 1
    DropdownMenuGroup(shapes = MenuDefaults.groupShapes()) {
        SelectableDropdownMenuItem(
            text = { Text(stringResource(titleRes)) },
            selected = false,
            leadingIcon = {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            },
            onClick = onBack,
            shapes = MenuDefaults.itemShape(index = 0, count = itemCount),
        )
        choices.forEachIndexed { index, (labelRes, flags) ->
            SelectableDropdownMenuItem(
                text = { Text(stringResource(labelRes)) },
                selected = flags == selectedFlags,
                selectedLeadingIcon = { CheckIcon() },
                onClick = { onSelect(flags) },
                shapes = MenuDefaults.itemShape(index = index + 1, count = itemCount),
            )
        }
    }
}

@Composable
private fun CheckIcon() {
    Icon(
        Icons.Filled.Check,
        contentDescription = null,
        modifier = Modifier.size(MenuDefaults.LeadingIconSize),
    )
}

@Composable
private fun SuiAppSearchList(
    apps: List<SuiApp>,
    listState: LazyListState,
    bottomPadding: Dp,
    enabled: Boolean,
    onOpenApp: (SuiApp) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Top,
        contentPadding = PaddingValues(bottom = 16.dp + bottomPadding),
    ) {
        if (apps.isEmpty()) {
            item(key = "sui_empty") {
                SegmentedColumn {
                    item {
                        SegmentedPreferenceItem(
                            title = stringResource(R.string.sui_permissions_empty),
                        )
                    }
                }
            }
        }
        splicedLazyColumnGroup(
            items = apps,
            key = { _, app -> app.uid },
            contentType = { _, _ -> "SuiApp" },
        ) { _, app ->
            SuiAppItem(app = app, enabled = enabled, onClick = { onOpenApp(app) })
        }
    }
}

@Composable
private fun SuiAppItem(
    app: SuiApp,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    SegmentedPreferenceItem(
        title = app.label,
        summary = app.packageName,
        enabled = enabled,
        onClick = onClick,
        titleMaxLines = 1,
        summaryMaxLines = 1,
        leading = app.packageInfo?.let { packageInfo ->
            {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(packageInfo)
                        .crossfade(true)
                        .build(),
                    contentDescription = app.label,
                    modifier = Modifier.size(48.dp),
                )
            }
        },
        trailing = { SuiModeTag(app.suiMode, app.suiMode.labelRes) },
    )
}

@Composable
private fun SuiModeTag(mode: SuiMode, @StringRes labelRes: Int) {
    val (background, content) = when (mode) {
        SuiMode.ROOT -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
        SuiMode.SHELL -> MaterialTheme.colorScheme.tertiary to MaterialTheme.colorScheme.onTertiary
        SuiMode.DENY ->
            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        SuiMode.HIDDEN ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        SuiMode.DEFAULT ->
            MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .padding(end = 4.dp)
            .background(color = background, shape = RoundedCornerShape(4.dp)),
    ) {
        Text(
            text = stringResource(labelRes),
            modifier = Modifier.padding(vertical = 2.dp, horizontal = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
        )
    }
}

@Composable
private fun SuiModeDialog(
    title: String,
    current: SuiMode,
    labelOf: (SuiMode) -> Int,
    onConfirm: (SuiMode) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember(current) { mutableStateOf(current) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            SegmentedColumn(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalPadding = 0.dp,
            ) {
                SuiMode.entries.forEach { mode ->
                    item(key = mode) {
                        SegmentedRadioItem(
                            title = stringResource(labelOf(mode)),
                            selected = mode == selected,
                            onClick = { selected = mode },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(selected)
                    onDismiss()
                },
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

/** Sui's own labels, including the "ask" wording for the default permission. */
private val SuiMode.labelRes: Int
    get() = when (this) {
        SuiMode.DEFAULT -> R.string.sui_mode_default
        SuiMode.ROOT -> R.string.sui_mode_root
        SuiMode.SHELL -> R.string.sui_mode_shell
        SuiMode.DENY -> R.string.sui_mode_deny
        SuiMode.HIDDEN -> R.string.sui_mode_hide
    }

private val SuiMode.defaultLabelRes: Int
    get() = if (this == SuiMode.DEFAULT) R.string.sui_mode_ask else labelRes
