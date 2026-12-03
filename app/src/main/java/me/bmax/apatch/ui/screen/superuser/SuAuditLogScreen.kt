package me.bmax.apatch.ui.screen.superuser

import me.bmax.apatch.ui.component.folk.FolkTextButton

import me.bmax.apatch.ui.component.folk.FolkIconButton

import me.bmax.apatch.ui.theme.tokens.FolkDimens
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import me.bmax.apatch.ui.navigation.Navigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import me.bmax.apatch.ui.LocalLayoutVariant
import me.bmax.apatch.ui.LayoutVariant
import me.bmax.apatch.ui.component.SearchAppBar
import me.bmax.apatch.ui.component.rememberSearchAppBarScrollBehavior
import me.bmax.apatch.ui.component.folk.FolkDialogSurface
import me.bmax.apatch.ui.component.folk.FolkScaffold
import me.bmax.apatch.util.SuAuditLog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import me.bmax.apatch.ui.theme.tokens.FolkShape

private const val MIN_REAL_TIMESTAMP = 1_000_000_000_000L

internal data class AuditRow(
    val key: String,
    val packageName: String?,
    val headline: String,
    val supporting: String,
    val trailing: String?,
    val detail: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuAuditLogScreen(navigator: Navigator) {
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
                        FolkIconButton(onClick = { showClearDialog = true }) {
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
    FolkDialogSurface(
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
                FolkTextButton(onClick = onDismiss) {
                    Text(text = stringResource(android.R.string.cancel))
                }
                FolkTextButton(onClick = onConfirm) {
                    Text(text = stringResource(R.string.su_audit_log_clear))
                }
            }
        }
    }
}
