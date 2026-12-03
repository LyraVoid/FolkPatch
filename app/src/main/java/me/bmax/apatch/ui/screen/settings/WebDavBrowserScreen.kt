package me.bmax.apatch.ui.screen.settings

import me.bmax.apatch.ui.theme.tokens.FolkType
import me.bmax.apatch.ui.theme.tokens.FolkDimens
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import coil.compose.AsyncImage
import coil.request.ImageRequest
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch
import me.bmax.apatch.R
import me.bmax.apatch.apApp
import me.bmax.apatch.data.backup.WEBDAV_PASSWORD_SECRET_KEY
import me.bmax.apatch.data.backup.WebDavPaths
import me.bmax.apatch.data.backup.device.KeystoreSecretStore
import me.bmax.apatch.data.backup.webdav.OkHttpWebDavTransport
import me.bmax.apatch.data.backup.webdav.WebDavBrowser
import me.bmax.apatch.data.backup.webdav.WebDavEntry
import me.bmax.apatch.core.ui.R as CoreR
import me.bmax.apatch.ui.component.folk.ExpressiveDialog
import me.bmax.apatch.ui.component.SegmentedColumn
import me.bmax.apatch.ui.component.SegmentedPreferenceItem
import me.bmax.apatch.ui.component.folk.FolkSettingsScaffold
import me.bmax.apatch.ui.navigation.Navigator
import me.bmax.apatch.ui.theme.BackupConfig
import me.bmax.apatch.util.ui.LocalSnackbarHost
import okhttp3.Credentials

private enum class PreviewKind { TEXT, IMAGE, BINARY }

private const val PREVIEW_LIMIT = 128L * 1024

private val PREVIEW_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

@Composable
fun WebDavBrowserScreen(navigator: Navigator, path: String) {
    val store = remember { KeystoreSecretStore(apApp) }
    val password = remember { store.get(WEBDAV_PASSWORD_SECRET_KEY).orEmpty() }
    val baseUrl = remember { WebDavPaths.joinBase(BackupConfig.webdavUrl, BackupConfig.webdavPath) }
    val authorization = remember { Credentials.basic(BackupConfig.webdavUsername, password, Charsets.UTF_8) }
    val browser = remember {
        WebDavBrowser(
            OkHttpWebDavTransport(apApp.okhttpClient, BackupConfig.webdavUsername, password),
            baseUrl,
        )
    }
    val scope = rememberCoroutineScope()

    var refresh by remember { mutableIntStateOf(0) }
    var entries by remember(path) { mutableStateOf<List<WebDavEntry>?>(null) }
    var error by remember(path) { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<WebDavEntry?>(null) }
    var pendingDelete by remember { mutableStateOf<WebDavEntry?>(null) }

    LaunchedEffect(path, refresh) {
        entries = null
        browser.list(path).fold(
            onSuccess = { entries = it; error = null },
            onFailure = { entries = emptyList(); error = it.message ?: it.toString() },
        )
    }

    FolkSettingsScaffold(
        title = folderTitle(path, stringResource(R.string.backup_webdav_browse)),
        onBack = { navigator.popBackStack() },
        snackbarHostState = LocalSnackbarHost.current,
    ) {
        item(key = "webdav_browser") {
            SegmentedColumn {
                val current = entries
                when {
                    current == null -> item(key = "loading") {
                        SegmentedPreferenceItem(
                            title = stringResource(R.string.backup_list_loading),
                            enabled = false,
                        )
                    }

                    error != null -> {
                        item(key = "error") {
                            SegmentedPreferenceItem(
                                title = stringResource(R.string.backup_webdav_test_failed),
                                summary = error,
                                enabled = false,
                            )
                        }
                        item(key = "retry") {
                            SegmentedPreferenceItem(
                                title = stringResource(R.string.backup_webdav_test),
                                onClick = { refresh++ },
                            )
                        }
                    }

                    current.isEmpty() -> item(key = "empty") {
                        SegmentedPreferenceItem(
                            title = stringResource(R.string.backup_list_empty),
                            enabled = false,
                        )
                    }

                    else -> current.forEach { entry ->
                        item(key = entry.relativePath) {
                            SegmentedPreferenceItem(
                                icon = if (entry.isCollection) {
                                    Icons.Outlined.Folder
                                } else {
                                    Icons.AutoMirrored.Outlined.InsertDriveFile
                                },
                                title = entry.name,
                                summary = if (entry.isCollection) null else describe(entry),
                                onClick = {
                                    if (entry.isCollection) {
                                        navigator.navigate(me.bmax.apatch.ui.navigation.Route.WebDavBrowser(entry.relativePath))
                                    } else {
                                        preview = entry
                                    }
                                },
                                trailing = if (entry.isCollection) null else {
                                    {
                                        TextButton(onClick = { pendingDelete = entry }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = stringResource(R.string.backup_delete_title),
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    preview?.let { entry ->
        WebDavPreviewDialog(
            entry = entry,
            browser = browser,
            authorization = authorization,
            onDelete = {
                preview = null
                pendingDelete = entry
            },
            onDismiss = { preview = null },
        )
    }

    pendingDelete?.let { entry ->
        ExpressiveDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.backup_delete_title)) },
            text = { Text(entry.name) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    scope.launch { browser.delete(entry.relativePath).onSuccess { refresh++ } }
                }) { Text(stringResource(CoreR.string.core_action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(CoreR.string.core_action_close))
                }
            },
        )
    }
}

@Composable
private fun WebDavPreviewDialog(
    entry: WebDavEntry,
    browser: WebDavBrowser,
    authorization: String,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val kind = remember(entry.relativePath) { previewKindOf(entry.name) }
    var loading by remember(entry.relativePath) { mutableStateOf(kind != PreviewKind.IMAGE) }
    var text by remember(entry.relativePath) { mutableStateOf<String?>(null) }
    var failure by remember(entry.relativePath) { mutableStateOf<String?>(null) }

    LaunchedEffect(entry.relativePath) {
        when (kind) {
            PreviewKind.IMAGE -> loading = false
            PreviewKind.TEXT -> browser.read(entry.relativePath, PREVIEW_LIMIT).fold(
                onSuccess = { text = it.toString(Charsets.UTF_8); failure = null; loading = false },
                onFailure = { failure = it.message ?: it.toString(); loading = false },
            )
            PreviewKind.BINARY -> {
                if (entry.name.endsWith(".img")) {
                    browser.read(entry.relativePath.removeSuffix(".img") + ".meta.json")
                        .onSuccess { text = it.toString(Charsets.UTF_8) }
                }
                loading = false
            }
        }
    }

    ExpressiveDialog(
        onDismissRequest = onDismiss,
        title = { Text(entry.name) },
        text = {
            when {
                loading -> CircularProgressIndicator()
                failure != null -> Text(failure.orEmpty())
                kind == PreviewKind.IMAGE -> AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(browser.resolve(entry.relativePath))
                        .addHeader("Authorization", authorization)
                        .build(),
                    contentDescription = entry.name,
                    modifier = Modifier.fillMaxWidth().heightIn(max = FolkDimens.Size320),
                )
                text != null -> Box(
                    modifier = Modifier.heightIn(max = FolkDimens.Size320).verticalScroll(rememberScrollState()),
                ) {
                    Text(text.orEmpty(), fontFamily = FontFamily.Monospace, fontSize = FolkType.CodeSize)
                }
                else -> Text(describe(entry))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(CoreR.string.core_action_close)) }
        },
        dismissButton = {
            TextButton(onClick = onDelete) { Text(stringResource(CoreR.string.core_action_delete)) }
        },
    )
}

private fun previewKindOf(name: String): PreviewKind = when (name.substringAfterLast('.', "").lowercase()) {
    "json", "txt", "xml", "md", "log", "sh", "prop", "cfg", "ini", "yaml", "yml", "toml" -> PreviewKind.TEXT
    "png", "jpg", "jpeg", "webp", "gif", "bmp" -> PreviewKind.IMAGE
    else -> PreviewKind.BINARY
}

private fun folderTitle(path: String, root: String): String =
    path.trim('/').substringAfterLast('/').ifEmpty { root }

private fun describe(entry: WebDavEntry): String {
    val size = formatSize(entry.sizeBytes)
    val modified = entry.lastModifiedEpochMs?.let {
        PREVIEW_DATE.format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()))
    }
    return if (modified != null) "$size · $modified" else size
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1 shl 30 -> "%.1f GiB".format(bytes.toDouble() / (1 shl 30))
    bytes >= 1 shl 20 -> "%.1f MiB".format(bytes.toDouble() / (1 shl 20))
    bytes >= 1 shl 10 -> "%.1f KiB".format(bytes.toDouble() / (1 shl 10))
    else -> "$bytes B"
}
