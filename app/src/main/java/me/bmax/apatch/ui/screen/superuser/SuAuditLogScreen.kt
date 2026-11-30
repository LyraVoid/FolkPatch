package me.bmax.apatch.ui.screen.superuser

import me.bmax.apatch.ui.theme.tokens.FolkDimens
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.nestedscroll.nestedScroll
import me.bmax.apatch.ui.LocalLayoutVariant
import me.bmax.apatch.ui.LayoutVariant
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.rememberSearchAppBarScrollBehavior
import me.bmax.apatch.ui.component.folk.ExpressiveDialog
import me.bmax.apatch.ui.component.folk.FolkLogEmptyState
import me.bmax.apatch.ui.component.folk.FolkScaffold
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import me.bmax.apatch.ui.component.folk.folkInsetColor
import me.bmax.apatch.ui.theme.tokens.LocalFolkWallpaperTokens
import me.bmax.apatch.util.SuAuditLog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import me.bmax.apatch.ui.theme.tokens.FolkShape

private const val MIN_REAL_TIMESTAMP = 1_000_000_000_000L

private data class AuditRow(
    val key: String,
    val packageName: String?,
    val headline: String,
    val supporting: String,
    val trailing: String?,
    val detail: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(wrappers = [me.bmax.apatch.ui.navigation.NavContainerTransformWrapper::class])
@Composable
fun SuAuditLogScreen(navigator: DestinationsNavigator) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val m3eLayout = LocalLayoutVariant.current == LayoutVariant.M3E
    val topAppBarScrollBehavior =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val searchBarScrollBehavior = rememberSearchAppBarScrollBehavior(topAppBarScrollBehavior)
    val scrollConnection = if (m3eLayout) searchBarScrollBehavior.nestedScrollConnection else null

    var showClearDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchText by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf<AuditRow?>(null) }

    var kernelEntries by remember { mutableStateOf<List<SuAuditLog.AuditEntry.KernelEntry>>(emptyList()) }
    var appEntries by remember { mutableStateOf<List<SuAuditLog.AuditEntry.AppEntry>>(emptyList()) }

    suspend fun reload() = withContext(Dispatchers.IO) {
        kernelEntries = SuAuditLog.getKernelEntries()
        appEntries = SuAuditLog.getAppEntries()
    }

    LaunchedEffect(Unit) { reload() }

    if (showClearDialog) {
        SuAuditClearDialog(
            onDismiss = { showClearDialog = false },
            onConfirm = {
                SuAuditLog.clearEntries()
                kernelEntries = emptyList()
                appEntries = emptyList()
                showClearDialog = false
                scope.launch { reload() }
            }
        )
    }

    detail?.let { entry ->
        AuditDetailDialog(entry = entry, onDismiss = { detail = null })
    }

    val tabs = listOf(
        stringResource(R.string.su_audit_tab_usage),
        stringResource(R.string.su_audit_tab_operations),
    )
    val pm = context.packageManager
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }
    val grant = stringResource(R.string.su_audit_action_grant)
    val revoke = stringResource(R.string.su_audit_action_revoke)
    val exclude = stringResource(R.string.su_audit_action_exclude)

    val rows = remember(selectedTab, searchText, kernelEntries, appEntries) {
        val all = if (selectedTab == 0) {
            kernelEntries.map { entry ->
                val label = uidLabel(pm, entry.uid)
                val target = if (entry.toUid == 0) "root" else "uid ${entry.toUid}"
                val time = if (entry.timestamp > MIN_REAL_TIMESTAMP) dateFormat.format(Date(entry.timestamp)) else null
                AuditRow(
                    key = "k-${entry.timestamp}-${entry.pid}",
                    packageName = packagesForUid(pm, entry.uid),
                    headline = "$label → $target",
                    supporting = listOfNotNull(time, entry.comm, "PID ${entry.pid}").joinToString(" · "),
                    trailing = null,
                    detail = buildString {
                        appendLine(label)
                        appendLine("→ $target")
                        if (time != null) appendLine(time)
                        appendLine("uid ${entry.uid}  pid ${entry.pid}  tgid ${entry.tgid}")
                        appendLine("comm ${entry.comm}")
                        append("scontext ${entry.scontext}")
                    },
                )
            }
        } else {
            appEntries.map { entry ->
                val label = appLabel(pm, entry.packageName)
                val action = when (entry.action) {
                    "GRANT" -> grant
                    "REVOKE" -> revoke
                    else -> exclude
                }
                val time = if (entry.timestamp > MIN_REAL_TIMESTAMP) dateFormat.format(Date(entry.timestamp)) else null
                AuditRow(
                    key = "a-${entry.packageName}-${entry.timestamp}",
                    packageName = entry.packageName,
                    headline = label,
                    supporting = listOfNotNull(time, entry.packageName).joinToString(" · "),
                    trailing = action,
                    detail = buildString {
                        appendLine(label)
                        appendLine(action)
                        if (time != null) appendLine(time)
                        appendLine("uid ${entry.uid}")
                        append("package ${entry.packageName}")
                    },
                )
            }
        }
        val query = searchText.trim()
        if (query.isEmpty()) all else all.filter {
            it.headline.contains(query, true) || it.supporting.contains(query, true)
        }
    }

    FolkScaffold(
        topBar = {
            SearchAppBar(
                largeTitle = m3eLayout,
                topSearch = !m3eLayout,
                collapsibleSearch = m3eLayout,
                scrollBehavior = if (m3eLayout) searchBarScrollBehavior else null,
                title = { Text(stringResource(R.string.su_audit_log_title)) },
                searchPlaceholder = stringResource(R.string.su_audit_log_search_hint),
                searchText = searchText,
                onSearchTextChange = { searchText = it },
                onClearClick = { searchText = "" },
                onBackClick = { navigator.popBackStack() },
                actions = {
                    if (kernelEntries.isNotEmpty() || appEntries.isNotEmpty()) {
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = stringResource(R.string.su_audit_log_clear),
                            )
                        }
                    }
                },
                defaultContent = { bottomPadding, _ ->
                    AuditLogBody(
                        rows = rows,
                        tabs = tabs,
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it },
                        listState = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = bottomPadding),
                        scrollConnection = scrollConnection,
                        onEntryClick = { detail = it },
                    )
                },
                searchContent = { bottomPadding, _ ->
                    AuditLogContent(
                        rows = rows,
                        listState = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = bottomPadding),
                        scrollConnection = scrollConnection,
                        onEntryClick = { detail = it },
                    )
                },
            )
        },
    ) { innerPadding ->
        AuditLogBody(
            rows = rows,
            tabs = tabs,
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            listState = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            scrollConnection = scrollConnection,
            onEntryClick = { detail = it },
        )
    }
}

@Composable
private fun AuditLogBody(
    rows: List<AuditRow>,
    tabs: List<String>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier,
    scrollConnection: NestedScrollConnection?,
    onEntryClick: (AuditRow) -> Unit,
) {
    Column(modifier = modifier) {
        AuditTabRow(
            tabs = tabs,
            selectedIndex = selectedTab,
            onSelect = onTabSelected,
        )
        AuditLogContent(
            rows = rows,
            listState = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            scrollConnection = scrollConnection,
            onEntryClick = onEntryClick,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuditTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val containerColor = if (LocalFolkWallpaperTokens.current != null) {
        Color.Transparent
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    PrimaryTabRow(
        selectedTabIndex = selectedIndex,
        containerColor = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        tabs.forEachIndexed { index, title ->
            Tab(
                selected = selectedIndex == index,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    onSelect(index)
                },
                selectedContentColor = MaterialTheme.colorScheme.primary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                text = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                    )
                },
            )
        }
    }
}

@Composable
private fun AuditLogContent(
    rows: List<AuditRow>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier,
    scrollConnection: NestedScrollConnection?,
    onEntryClick: (AuditRow) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = if (scrollConnection != null) {
            modifier.nestedScroll(scrollConnection)
        } else {
            modifier
        },
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 8.dp,
        ),
    ) {
        if (rows.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(FolkDimens.Size300),
                    contentAlignment = Alignment.Center,
                ) {
                    FolkLogEmptyState(
                        icon = Icons.AutoMirrored.Outlined.Article,
                        title = stringResource(R.string.su_audit_log_empty),
                    )
                }
            }
        } else {
            itemsIndexed(rows, key = { _, row -> row.key }) { index, row ->
                SegmentedListItem(
                    shapes = ListItemDefaults.segmentedShapes(index, rows.size),
                    colors = ListItemDefaults.segmentedColors(),
                    leadingContent = {
                        RowAppIcon(packageName = row.packageName, fallback = row.headline)
                    },
                    content = {
                        Text(
                            text = row.headline,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    },
                    supportingContent = {
                        Text(
                            text = row.supporting,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingContent = row.trailing?.let { trailing ->
                        {
                            Text(
                                text = trailing,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    onClick = { onEntryClick(row) },
                    modifier = Modifier.padding(top = if (index == 0) 0.dp else ListItemDefaults.SegmentedGap),
                )
            }
        }

        item {
            Spacer(
                Modifier.height(
                    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                            WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()
                )
            )
        }
    }
}

@Composable
private fun RowAppIcon(packageName: String?, fallback: String) {
    val context = LocalContext.current
    val info = remember(packageName) {
        packageName?.let {
            try {
                context.packageManager.getPackageInfo(it, 0)
            } catch (_: Exception) {
                null
            }
        }
    }
    if (info != null) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(info).crossfade(true).build(),
            contentDescription = null,
            modifier = Modifier
                .size(FolkDimens.Size40)
                .clip(CircleShape),
        )
    } else {
        Box(
            modifier = Modifier
                .size(FolkDimens.Size40)
                .clip(CircleShape)
                .background(folkInsetColor()),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = fallback.take(1).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuditDetailDialog(
    entry: AuditRow,
    onDismiss: () -> Unit,
) {
    ExpressiveDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(FolkDimens.Size24)) {
            Text(
                text = entry.headline,
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(FolkDimens.Size16))
            SelectionContainer {
                Text(
                    text = entry.detail,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            }
            Spacer(Modifier.height(FolkDimens.Size16))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        }
    }
}

private fun packagesForUid(pm: android.content.pm.PackageManager, uid: Int): String? =
    try {
        pm.getPackagesForUid(uid)?.firstOrNull()
    } catch (_: Exception) {
        null
    }

private fun uidLabel(pm: android.content.pm.PackageManager, uid: Int): String {
    val packages = try {
        pm.getPackagesForUid(uid)
    } catch (_: Exception) {
        null
    }
    if (packages.isNullOrEmpty()) return "UID $uid"
    return appLabel(pm, packages[0])
}

private fun appLabel(pm: android.content.pm.PackageManager, packageName: String): String = try {
    pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString()
} catch (_: Exception) {
    packageName
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuAuditClearDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    ExpressiveDialog(
        onDismissRequest = onDismiss,
        width = FolkDimens.Size320,
        shape = FolkShape.Corner20,
        blurBehind = false,
    ) {
        Column(modifier = Modifier.padding(FolkDimens.Size24)) {
            Text(
                text = stringResource(R.string.su_audit_log_clear),
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(FolkDimens.Size16))
            Text(
                text = stringResource(R.string.su_audit_log_clear_confirm),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(FolkDimens.Size24))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(android.R.string.cancel))
                }
                TextButton(onClick = onConfirm) {
                    Text(text = stringResource(R.string.su_audit_log_clear))
                }
            }
        }
    }
}
