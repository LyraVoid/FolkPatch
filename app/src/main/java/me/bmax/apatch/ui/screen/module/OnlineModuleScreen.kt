package me.bmax.apatch.ui.screen.module

import me.bmax.apatch.ui.theme.tokens.FolkDimens
import me.bmax.apatch.ui.screen.patches.MODULE_TYPE

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.ramcosta.composedestinations.generated.destinations.InstallScreenDestination
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.folk.ExpressiveDialog
import me.bmax.apatch.ui.component.folk.FolkLoadingIndicator
import me.bmax.apatch.ui.component.OnlineModuleCard
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.folk.FolkScaffold
import me.bmax.apatch.ui.component.rememberSearchAppBarScrollBehavior
import me.bmax.apatch.ui.viewmodel.OnlineModuleViewModel
import me.bmax.apatch.ui.viewmodel.RepoModuleViewModel
import me.bmax.apatch.util.DownloadListener
import me.bmax.apatch.util.download
import me.bmax.apatch.util.ui.showToast
import me.bmax.apatch.ui.component.folk.FolkStateView
import me.bmax.apatch.ui.component.folk.FolkStateTone
import me.bmax.apatch.ui.theme.tokens.FolkShape
import androidx.compose.material.icons.outlined.Warning

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Destination<RootGraph>(wrappers = [me.bmax.apatch.ui.navigation.NavContainerTransformWrapper::class])
@Composable
fun OnlineModuleScreen(navigator: DestinationsNavigator) {
    val viewModel = viewModel<OnlineModuleViewModel>()
    val repoViewModel = viewModel<RepoModuleViewModel>()
    val context = LocalContext.current

    val prefs = remember { APApplication.sharedPreferences }
    var sourceType by remember { mutableStateOf(prefs.getString("online_module_source", "official") ?: "official") }
    var repoUrl by remember { mutableStateOf(prefs.getString("custom_repo_url", "") ?: "") }
    var showSourceMenu by remember { mutableStateOf(false) }
    var showRepoUrlDialog by remember { mutableStateOf(false) }
    var showRepoSelectDialog by remember { mutableStateOf(false) }
    val topAppBarScrollBehavior =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val searchBarScrollBehavior = rememberSearchAppBarScrollBehavior(topAppBarScrollBehavior)
    val officialGridState = rememberLazyGridState()
    val repoGridState = rememberLazyGridState()
    val searchOfficialGridState = rememberLazyGridState()
    val searchRepoGridState = rememberLazyGridState()

    LaunchedEffect(Unit) {
        if (viewModel.modules.isEmpty() && sourceType == "official") {
            viewModel.fetchModules()
        }
    }

    FolkScaffold(
        topBar = {
            SearchAppBar(
                largeTitle = true,
                collapsibleSearch = true,
                scrollBehavior = searchBarScrollBehavior,
                title = { Text(stringResource(R.string.online_module_title)) },
                searchText = if (sourceType == "official") viewModel.searchQuery else repoViewModel.searchQuery,
                onSearchTextChange = {
                    if (sourceType == "official") viewModel.onSearchQueryChange(it)
                    else repoViewModel.onSearchQueryChange(it)
                },
                onClearClick = {
                    if (sourceType == "official") viewModel.onSearchQueryChange("")
                    else repoViewModel.onSearchQueryChange("")
                },
                onBackClick = { navigator.popBackStack() },
                defaultContent = { bottomPadding, _ ->
                    OnlineModuleFullScreenContent(
                        sourceType = sourceType,
                        viewModel = viewModel,
                        repoViewModel = repoViewModel,
                        repoUrl = repoUrl,
                        context = context,
                        officialGridState = searchOfficialGridState,
                        repoGridState = searchRepoGridState,
                        bottomPadding = bottomPadding,
                    )
                },
                searchContent = { bottomPadding, _ ->
                    OnlineModuleFullScreenContent(
                        sourceType = sourceType,
                        viewModel = viewModel,
                        repoViewModel = repoViewModel,
                        repoUrl = repoUrl,
                        context = context,
                        officialGridState = searchOfficialGridState,
                        repoGridState = searchRepoGridState,
                        bottomPadding = bottomPadding,
                    )
                },
                trailingActions = {
                    val haptic = LocalHapticFeedback.current
                    IconButton(onClick = { showSourceMenu = true }) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = stringResource(R.string.online_module_source_title))
                    }
                    val sources = listOf(
                        "official" to R.string.online_module_source_official,
                        "cluster" to R.string.online_module_source_cluster,
                        "custom" to R.string.online_module_source_custom,
                    )
                    DropdownMenuPopup(
                        expanded = showSourceMenu,
                        onDismissRequest = { showSourceMenu = false },
                    ) {
                        DropdownMenuGroup(shapes = MenuDefaults.groupShapes()) {
                            sources.forEachIndexed { index, (source, labelRes) ->
                                SelectableDropdownMenuItem(
                                    text = { Text(stringResource(labelRes)) },
                                    selected = sourceType == source,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                        showSourceMenu = false
                                        when (source) {
                                            "official" -> {
                                                sourceType = "official"
                                                prefs.edit().putString("online_module_source", "official").apply()
                                            }
                                            "cluster" -> showRepoSelectDialog = true
                                            else -> showRepoUrlDialog = true
                                        }
                                    },
                                    shapes = MenuDefaults.itemShape(index = index, count = sources.size),
                                    selectedLeadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)) {
            if (sourceType == "official") {
                OfficialContent(
                    viewModel = viewModel,
                    context = context,
                    state = officialGridState,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(searchBarScrollBehavior.nestedScrollConnection),
                )
            } else {
                RepoContent(
                    viewModel = repoViewModel,
                    repoUrl = repoUrl,
                    context = context,
                    state = repoGridState,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(searchBarScrollBehavior.nestedScrollConnection),
                )
            }
        }

        DownloadListener(context) { uri ->
            navigator.navigate(InstallScreenDestination(uri, MODULE_TYPE.APM))
        }
    }

    if (showRepoUrlDialog) {
        RepoUrlDialog(
            initialUrl = repoUrl,
            onDismiss = { showRepoUrlDialog = false },
            onConfirm = { url ->
                repoUrl = url
                prefs.edit().putString("custom_repo_url", url).apply()
                sourceType = "custom"
                prefs.edit().putString("online_module_source", "custom").apply()
                showRepoUrlDialog = false
                repoViewModel.resetModules()
                repoViewModel.fetchModules(url)
            }
        )
    }

    if (showRepoSelectDialog) {
        RepoSelectDialog(
            viewModel = repoViewModel,
            onRepoSelected = { url ->
                repoUrl = url
                prefs.edit().putString("custom_repo_url", url).apply()
                sourceType = "cluster"
                prefs.edit().putString("online_module_source", "cluster").apply()
                showRepoSelectDialog = false
                repoViewModel.resetModules()
                repoViewModel.fetchModules(url)
            },
            onDismiss = { showRepoSelectDialog = false }
        )
    }
}

@Composable
private fun OnlineModuleFullScreenContent(
    sourceType: String,
    viewModel: OnlineModuleViewModel,
    repoViewModel: RepoModuleViewModel,
    repoUrl: String,
    context: Context,
    officialGridState: LazyGridState,
    repoGridState: LazyGridState,
    bottomPadding: Dp,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = bottomPadding),
    ) {
        if (sourceType == "official") {
            OfficialContent(
                viewModel = viewModel,
                context = context,
                state = officialGridState,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            RepoContent(
                viewModel = repoViewModel,
                repoUrl = repoUrl,
                context = context,
                state = repoGridState,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun OfficialContent(
    viewModel: OnlineModuleViewModel,
    context: Context,
    state: LazyGridState,
    modifier: Modifier,
) {
    LaunchedEffect(Unit) {
        if (viewModel.modules.isEmpty() && !viewModel.isRefreshing) {
            viewModel.fetchModules()
        }
    }

    Box(modifier = modifier) {
        if (viewModel.isRefreshing) {
            FolkLoadingIndicator(
                text = stringResource(R.string.loading_modules),
                modifier = Modifier.align(Alignment.Center)
            )
        } else if (viewModel.errorMessage != null) {
            FolkStateView(
                title = viewModel.errorMessage ?: "Unknown error",
                icon = Icons.Outlined.Warning,
                tone = FolkStateTone.Critical,
                action = {
                    Button(onClick = { viewModel.fetchModules() }) {
                        Text(stringResource(R.string.retry))
                    }
                },
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = FolkDimens.Size320),
                modifier = Modifier.fillMaxSize(),
                state = state,
                contentPadding = PaddingValues(FolkDimens.Size16),
                horizontalArrangement = Arrangement.spacedBy(FolkDimens.Size12),
                verticalArrangement = Arrangement.spacedBy(FolkDimens.Size12),
            ) {
                items(viewModel.modules, key = { it.name }) { module ->
                    OnlineModuleItem(module, context)
                }
            }
        }
    }
}

@Composable
private fun RepoContent(
    viewModel: RepoModuleViewModel,
    repoUrl: String,
    context: Context,
    state: LazyGridState,
    modifier: Modifier,
) {
    LaunchedEffect(repoUrl) {
        if (viewModel.modules.isEmpty() && !viewModel.isRefreshing) {
            viewModel.fetchModules(repoUrl)
        }
    }

    Box(modifier = modifier) {
        if (viewModel.isRefreshing) {
            FolkLoadingIndicator(
                text = stringResource(R.string.loading_modules),
                modifier = Modifier.align(Alignment.Center)
            )
        } else if (viewModel.errorMessage != null) {
            FolkStateView(
                title = viewModel.errorMessage ?: "Unknown error",
                icon = Icons.Outlined.Warning,
                tone = FolkStateTone.Critical,
                action = {
                    Button(onClick = { viewModel.fetchModules(repoUrl) }) {
                        Text(stringResource(R.string.retry))
                    }
                },
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = FolkDimens.Size320),
                modifier = Modifier.fillMaxSize(),
                state = state,
                contentPadding = PaddingValues(FolkDimens.Size16),
                horizontalArrangement = Arrangement.spacedBy(FolkDimens.Size12),
                verticalArrangement = Arrangement.spacedBy(FolkDimens.Size12),
            ) {
                items(viewModel.modules, key = { it.id }) { module ->
                    OnlineModuleCard(
                        name = module.name,
                        version = module.version,
                        description = module.description,
                        typeLabel = "APM",
                        versionLabel = stringResource(R.string.apm_version),
                        downloadContentDescription = stringResource(R.string.online_module_download_notification, module.name),
                        onDownload = {
                            val latestVersion = module.versions.firstOrNull()
                            if (latestVersion != null) {
                                download(
                                    context = context,
                                    url = latestVersion.zipUrl,
                                    fileName = "${module.name}-${module.version}.zip",
                                    description = module.description,
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RepoSelectDialog(
    viewModel: RepoModuleViewModel,
    onRepoSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var showManualInput by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (viewModel.repositories.isEmpty() && !viewModel.isReposLoading) {
            viewModel.fetchRepositories()
        }
    }

    if (showManualInput) {
        RepoUrlDialog(
            initialUrl = "",
            onDismiss = { showManualInput = false },
            onConfirm = { url ->
                showManualInput = false
                onRepoSelected(url)
            }
        )
        return
    }

    ExpressiveDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(vertical = FolkDimens.Size24)) {
            Text(
                text = stringResource(R.string.online_module_select_repo),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = FolkDimens.Size24),
            )
            Spacer(Modifier.height(FolkDimens.Size16))
            when {
                viewModel.isReposLoading -> Box(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    FolkLoadingIndicator()
                }

                viewModel.repositories.isEmpty() -> Text(
                    text = stringResource(R.string.online_module_repo_url_title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = FolkDimens.Size24),
                )

                else -> Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    SegmentedColumn {
                        viewModel.repositories.forEach { repo ->
                            item(repo.url) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onRepoSelected(repo.url) }
                                        .padding(
                                            horizontal = FolkDimens.Size16,
                                            vertical = FolkDimens.Size12,
                                        ),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = repo.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (repo.modulesCount > 0) {
                                            Text(
                                                text = stringResource(
                                                    R.string.online_module_module_count,
                                                    repo.modulesCount,
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    if (repo.description.isNotEmpty()) {
                                        Text(
                                            text = repo.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = FolkDimens.Size4),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(FolkDimens.Size8))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FolkDimens.Size16),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = { showManualInput = true }) {
                    Text(stringResource(R.string.online_module_enter_url_manually))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    }
}

@Composable
private fun RepoUrlDialog(
    initialUrl: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var inputUrl by remember { mutableStateOf(initialUrl) }
    val isValid = inputUrl.isNotBlank() &&
        (inputUrl.startsWith("http://") || inputUrl.startsWith("https://"))

    ExpressiveDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(FolkDimens.Size24)) {
            Text(
                text = stringResource(R.string.online_module_repo_url_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(FolkDimens.Size16))
            OutlinedTextField(
                value = inputUrl,
                onValueChange = { inputUrl = it },
                label = { Text(stringResource(R.string.online_module_repo_url_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(FolkDimens.Size16))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
                TextButton(onClick = { onConfirm(inputUrl) }, enabled = isValid) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    }
}

@Composable
fun OnlineModuleItem(module: OnlineModuleViewModel.OnlineModule, context: Context) {
    val downloadStartText = stringResource(R.string.online_module_download_start, module.name)
    val downloadNotificationText = stringResource(R.string.online_module_download_notification, module.name)

    OnlineModuleCard(
        name = module.name,
        version = module.version,
        description = module.description,
        typeLabel = "APM",
        versionLabel = stringResource(R.string.apm_version),
        downloadContentDescription = downloadStartText,
        onDownload = {
            showToast(context, downloadNotificationText)
            download(
                context = context,
                url = module.url,
                fileName = "${module.name}-${module.version}.zip",
                description = downloadStartText,
                onDownloading = {},
                onDownloaded = {},
            )
        },
    )
}
