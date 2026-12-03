package me.bmax.apatch.ui.screen.theme

import me.bmax.apatch.ui.theme.tokens.FolkDimens
import me.bmax.apatch.ui.component.folk.FolkTextButton

import me.bmax.apatch.ui.component.folk.FolkButton

import me.bmax.apatch.ui.component.folk.FolkIconButton

import me.bmax.apatch.ui.navigation.Route
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import me.bmax.apatch.ui.component.folk.FolkLoadingIndicator
import me.bmax.apatch.ui.component.folk.FolkStateView
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import me.bmax.apatch.ui.component.folk.rememberNavOriginClick
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.viewmodel.compose.viewModel
import me.bmax.apatch.ui.navigation.Navigator
import java.io.File
import kotlinx.coroutines.launch
import me.bmax.apatch.R
import me.bmax.apatch.data.themestore.DownloadStatus
import me.bmax.apatch.data.themestore.LocalTheme
import me.bmax.apatch.data.themestore.RemoteTheme
import me.bmax.apatch.data.themestore.ThemeStoreMode
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.folk.FolkScaffold
import me.bmax.apatch.ui.component.folk.TopBarBackButton
import me.bmax.apatch.ui.component.rememberThemeImportRequest
import me.bmax.apatch.ui.theme.tokens.FolkShape
import me.bmax.apatch.ui.theme.tokens.FolkType
import me.bmax.apatch.ui.ThemePreviewActivity
import me.bmax.apatch.ui.viewmodel.ThemeStoreViewModel

@Composable
fun ThemeStoreScreen(navigator: Navigator) {
    val context = LocalContext.current
    val viewModel = viewModel<ThemeStoreViewModel>(
        factory = ThemeStoreViewModel.Factory(androidx.compose.ui.platform.LocalContext.current),
    )
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
    val pullToRefreshState = rememberPullToRefreshState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val gridState = rememberLazyStaggeredGridState()
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(Unit) { viewModel.syncThemeStoreMode() }
    val progressMap by viewModel.downloadProgress.collectAsState()

    val appliedMessage = stringResource(R.string.theme_store_applied)
    val applyFailedMessage = stringResource(R.string.theme_store_apply_failed)
    val requestImport = rememberThemeImportRequest { result ->
        scope.launch {
            snackbarHostState.showSnackbar(
                if (result.isSuccess) appliedMessage
                else "$applyFailedMessage: ${result.exceptionOrNull()?.message.orEmpty()}",
            )
        }
    }
    val downloadFailedMessage = stringResource(R.string.theme_store_download_failed)

    var selectedTheme by remember { mutableStateOf<RemoteTheme?>(null) }
    var downloadingTheme by remember { mutableStateOf<RemoteTheme?>(null) }
    var completedTheme by remember { mutableStateOf<RemoteTheme?>(null) }
    var showFilter by remember { mutableStateOf(false) }
    var onboardingDismissed by remember { mutableStateOf(false) }

    val showOnboarding = !onboardingDismissed && viewModel.themeStoreMode == ThemeStoreMode.UNSET
    val downloading = downloadingTheme
    LaunchedEffect(progressMap, downloading) {
        if (downloading == null) return@LaunchedEffect
        when (progressMap[downloading.id]?.status) {
            DownloadStatus.COMPLETED -> {
                downloadingTheme = null
                completedTheme = downloading
            }
            DownloadStatus.FAILED -> {
                downloadingTheme = null
                snackbarHostState.showSnackbar(
                    progressMap[downloading.id]?.errorMessage ?: downloadFailedMessage,
                )
            }
            else -> Unit
        }
    }

    FolkScaffold(
        snackbarHostState = snackbarHostState,
        topBar = {
            SearchAppBar(
                snackbarHostState = snackbarHostState,
                title = { Text(stringResource(R.string.theme_store_title)) },
                searchText = viewModel.searchQuery,
                onSearchTextChange = viewModel::onSearchQueryChange,
                onClearClick = { viewModel.onSearchQueryChange("") },
                scrollBehavior = scrollBehavior,
                largeTitle = true,
                topSearch = true,
                navigationIcon = {
                    TopBarBackButton(onClick = { navigator.popBackStack() })
                },
                actions = {
                    if (!viewModel.isCompatMode) {
                        val (anchor, open) = rememberNavOriginClick {
                            navigator.navigate(Route.MyThemes)
                        }
                        FolkIconButton(onClick = open, modifier = anchor) {
                            Icon(
                                Icons.Filled.ColorLens,
                                contentDescription = stringResource(R.string.my_themes_title),
                            )
                        }
                    }
                    FolkIconButton(onClick = { showFilter = true }) {
                        Icon(
                            Icons.Filled.FilterList,
                            contentDescription = stringResource(R.string.theme_store_filter_title),
                        )
                    }
                },
                searchContent = { bottomPadding, _ ->
                    ThemeResults(
                        themes = viewModel.themes,
                        localThemes = viewModel.localThemes,
                        contentPadding = searchContentPadding(bottomPadding),
                        onSelect = { selectedTheme = it },
                    )
                },
                defaultContent = { bottomPadding, _ ->
                    ThemeResults(
                        themes = viewModel.themes,
                        localThemes = viewModel.localThemes,
                        contentPadding = searchContentPadding(bottomPadding),
                        onSelect = { selectedTheme = it },
                    )
                },
            )
        },
    ) { paddingValues ->
        Box(Modifier.fillMaxSize().padding(paddingValues)) {
            when {
                viewModel.isRefreshing && viewModel.themes.isEmpty() ->
                    FolkLoadingIndicator(modifier = Modifier.align(Alignment.Center))
                viewModel.errorMessage != null && viewModel.themes.isEmpty() -> FolkStateView(
                    title = viewModel.errorMessage.orEmpty(),
                    action = {
                        FolkButton(onClick = viewModel::refresh) {
                            Text(stringResource(R.string.theme_store_retry))
                        }
                    },
                )
                viewModel.themes.isEmpty() -> EmptyThemes(
                    stringResource(R.string.theme_store_empty),
                    Modifier.fillMaxSize(),
                )
                else -> PullToRefreshBox(
                    modifier = Modifier.fillMaxSize(),
                    isRefreshing = viewModel.isRefreshing,
                    onRefresh = viewModel::refresh,
                    state = pullToRefreshState,
                    indicator = {
                        PullToRefreshDefaults.LoadingIndicator(
                            modifier = Modifier.align(Alignment.TopCenter),
                            isRefreshing = viewModel.isRefreshing,
                            state = pullToRefreshState,
                        )
                    },
                ) {
                    ThemeResults(
                        themes = viewModel.themes,
                        localThemes = viewModel.localThemes,
                        contentPadding = PaddingValues(FolkDimens.Size16),
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        gridState = gridState,
                        onSelect = { selectedTheme = it },
                    )
                }
            }
        }
    }

    selectedTheme?.let { detail ->
        ThemeDetailDialog(
            theme = detail,
            isDownloaded = viewModel.isThemeDownloaded(detail.id),
            isDownloading = viewModel.isThemeDownloading(detail.id),
            compatMode = viewModel.isCompatMode,
            onApply = {
                scope.launch {
                    val local = viewModel.localThemes.firstOrNull { it.id == detail.id }
                    if (local != null) requestImport(Uri.fromFile(File(local.localPath)))
                    else snackbarHostState.showSnackbar(applyFailedMessage)
                }
                selectedTheme = null
            },
            onPreview = {
                viewModel.localThemes.firstOrNull { it.id == detail.id }?.let { local ->
                    ThemePreviewActivity.start(context, Uri.fromFile(File(local.localPath)))
                }
                selectedTheme = null
            },
            onDownload = {
                if (viewModel.isCompatMode) {
                    runCatching { uriHandler.openUri(detail.downloadUrl) }.onFailure {
                        scope.launch { snackbarHostState.showSnackbar(downloadFailedMessage) }
                    }
                } else {
                    viewModel.startDownload(detail)
                    if (viewModel.isThemeDownloading(detail.id)) downloadingTheme = detail
                }
                selectedTheme = null
            },
            onDismiss = { selectedTheme = null },
        )
    }

    downloadingTheme?.let { theme ->
        ThemeDownloadDialog(
            theme = theme,
            progress = progressMap[theme.id],
            onCancel = {
                viewModel.cancelDownload(theme.id)
                downloadingTheme = null
            },
            onPause = {
                if (progressMap[theme.id]?.status == DownloadStatus.PAUSED) {
                    viewModel.startDownload(theme)
                } else {
                    viewModel.pauseDownload(theme.id)
                }
            },
        )
    }

    completedTheme?.let { theme ->
        AlertDialog(
            onDismissRequest = { completedTheme = null },
            title = { Text(stringResource(R.string.theme_store_download_complete)) },
            text = {
                Text(stringResource(R.string.theme_store_download_complete_message, theme.name))
            },
            confirmButton = {
                FolkButton(onClick = {
                    scope.launch {
                        val local = viewModel.localThemes.firstOrNull { it.id == theme.id }
                        if (local != null) requestImport(Uri.fromFile(File(local.localPath)))
                        else snackbarHostState.showSnackbar(applyFailedMessage)
                    }
                    completedTheme = null
                }) {
                    Text(stringResource(R.string.theme_store_apply))
                }
            },
            dismissButton = {
                FolkTextButton(onClick = {
                    completedTheme = null
                    navigator.navigate(Route.MyThemes)
                }) {
                    Text(stringResource(R.string.theme_store_go_my_themes))
                }
            },
        )
    }

    if (showFilter) {
        ThemeFilterDialog(
            currentAuthor = viewModel.filterAuthor,
            currentSource = viewModel.filterSource,
            currentTypePhone = viewModel.filterTypePhone,
            currentTypeTablet = viewModel.filterTypeTablet,
            onApply = { author, source, phone, tablet ->
                viewModel.updateFilters(author, source, phone, tablet)
                showFilter = false
            },
            onReset = {
                viewModel.updateFilters("", ThemeStoreViewModel.SOURCE_ALL, true, true)
                showFilter = false
            },
            onDismiss = { showFilter = false },
        )
    }

    if (showOnboarding) {
        ThemeStoreModeOnboardingDialog(
            onPick = viewModel::updateThemeStoreMode,
            onDismiss = { onboardingDismissed = true },
        )
    }
}

@Composable
private fun ThemeStoreModeOnboardingDialog(
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.theme_store_mode_onboarding_title)) },
        text = {
            Column {
                Text(stringResource(R.string.theme_store_mode_onboarding_msg), style = FolkType.Summary)
                Spacer(Modifier.height(FolkDimens.Size16))
                ThemeStoreModeOption(
                    title = stringResource(R.string.theme_store_mode_builtin),
                    description = stringResource(R.string.theme_store_mode_builtin_desc),
                    onClick = { onPick(ThemeStoreMode.BUILTIN) },
                )
                Spacer(Modifier.height(FolkDimens.Size8))
                ThemeStoreModeOption(
                    title = stringResource(R.string.theme_store_mode_compat),
                    description = stringResource(R.string.theme_store_mode_compat_desc),
                    onClick = { onPick(ThemeStoreMode.COMPAT) },
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            FolkTextButton(onClick = onDismiss) {
                Text(stringResource(R.string.theme_store_cancel))
            }
        },
    )
}

@Composable
private fun ThemeStoreModeOption(
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(title, style = FolkType.Title)
            Text(description, style = FolkType.Caption)
        }
    }
}

fun searchContentPadding(bottomPadding: Dp) = PaddingValues(
    start = FolkDimens.Size16,
    end = FolkDimens.Size16,
    top = FolkDimens.Size8,
    bottom = FolkDimens.Size16 + bottomPadding,
)

@Composable
private fun ThemeResults(
    themes: List<RemoteTheme>,
    localThemes: List<LocalTheme>,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    gridState: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    onSelect: (RemoteTheme) -> Unit,
) {
    if (themes.isEmpty()) {
        EmptyThemes(stringResource(R.string.theme_store_empty), Modifier.fillMaxSize())
        return
    }
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(FolkDimens.Size128),
        modifier = modifier.fillMaxSize(),
        state = gridState,
        contentPadding = contentPadding,
        verticalItemSpacing = FolkDimens.Size12,
        horizontalArrangement = Arrangement.spacedBy(FolkDimens.Size12),
    ) {
        items(themes, key = { it.id }) { theme ->
            val local = localThemes.firstOrNull { it.id == theme.id }
            ThemePreviewCard(
                name = theme.name,
                model = local?.previewImagePath
                    ?.let(::File)
                    ?.takeIf(File::exists)
                    ?: theme.previewUrl.takeIf(String::isNotBlank),
                onClick = { onSelect(theme) },
            )
        }
    }
}

@Composable
private fun ThemeDetailDialog(
    theme: RemoteTheme,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    compatMode: Boolean,
    onApply: () -> Unit,
    onPreview: () -> Unit,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(theme.name) },
        text = {
            Column {
                Text(stringResource(R.string.theme_store_author, theme.author), style = FolkType.Summary)
                if (theme.version.isNotBlank()) {
                    Text(stringResource(R.string.theme_store_version, theme.version), style = FolkType.Caption)
                }
                Text(stringResource(R.string.theme_store_source_value, theme.source), style = FolkType.Caption)
                if (theme.description.isNotBlank()) {
                    Spacer(Modifier.height(FolkDimens.Size8))
                    Text(theme.description, style = FolkType.Summary)
                }
                if (compatMode && !isDownloaded) {
                    Spacer(Modifier.height(FolkDimens.Size8))
                    Text(
                        stringResource(R.string.theme_store_mode_compat_hint),
                        style = FolkType.Caption,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        confirmButton = {
            when {
                isDownloaded -> Button(onClick = onApply) {
                    Text(stringResource(R.string.theme_store_apply))
                }
                isDownloading -> LoadingIndicator(modifier = Modifier.width(FolkDimens.Size24))
                else -> Button(onClick = onDownload) {
                    Text(stringResource(R.string.theme_store_download))
                }
            }
        },
        dismissButton = {
            Row {
                FolkTextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.theme_store_cancel))
                }
                if (isDownloaded) {
                    FolkTextButton(onClick = onPreview) {
                        Text(stringResource(R.string.theme_preview_action))
                    }
                }
            }
        },
    )
}

@Composable
private fun ThemeFilterDialog(
    currentAuthor: String,
    currentSource: String,
    currentTypePhone: Boolean,
    currentTypeTablet: Boolean,
    onApply: (String, String, Boolean, Boolean) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var author by remember { mutableStateOf(currentAuthor) }
    var source by remember { mutableStateOf(currentSource) }
    var phone by remember { mutableStateOf(currentTypePhone) }
    var tablet by remember { mutableStateOf(currentTypeTablet) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.theme_store_filter_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text(stringResource(R.string.theme_store_filter_author)) },
                    singleLine = true,
                    shape = FolkShape.Corner16,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(FolkDimens.Size16))
                Text(stringResource(R.string.theme_store_filter_source), style = FolkType.Title)
                Spacer(Modifier.height(FolkDimens.Size4))
                androidx.compose.foundation.layout.Row(
                    horizontalArrangement = Arrangement.spacedBy(FolkDimens.Size8),
                ) {
                    FilterChip(
                        selected = source == ThemeStoreViewModel.SOURCE_ALL,
                        onClick = { source = ThemeStoreViewModel.SOURCE_ALL },
                        label = { Text(stringResource(R.string.theme_store_filter_all)) },
                    )
                    FilterChip(
                        selected = source == ThemeStoreViewModel.SOURCE_OFFICIAL,
                        onClick = { source = ThemeStoreViewModel.SOURCE_OFFICIAL },
                        label = { Text(stringResource(R.string.theme_source_official)) },
                    )
                    FilterChip(
                        selected = source == ThemeStoreViewModel.SOURCE_THIRD_PARTY,
                        onClick = { source = ThemeStoreViewModel.SOURCE_THIRD_PARTY },
                        label = { Text(stringResource(R.string.theme_source_third_party)) },
                    )
                }
                Spacer(Modifier.height(FolkDimens.Size16))
                Text(stringResource(R.string.theme_store_filter_type), style = FolkType.Title)
                Spacer(Modifier.height(FolkDimens.Size4))
                androidx.compose.foundation.layout.Row(
                    horizontalArrangement = Arrangement.spacedBy(FolkDimens.Size8),
                ) {
                    FilterChip(
                        selected = phone,
                        onClick = { phone = !phone },
                        label = { Text(stringResource(R.string.theme_type_phone)) },
                    )
                    FilterChip(
                        selected = tablet,
                        onClick = { tablet = !tablet },
                        label = { Text(stringResource(R.string.theme_type_tablet)) },
                    )
                }
            }
        },
        confirmButton = {
            FolkButton(onClick = { onApply(author, source, phone, tablet) }) {
                Text(stringResource(R.string.theme_store_filter_apply))
            }
        },
        dismissButton = {
            FolkTextButton(onClick = onReset) {
                Text(stringResource(R.string.theme_store_filter_reset))
            }
        },
    )
}
