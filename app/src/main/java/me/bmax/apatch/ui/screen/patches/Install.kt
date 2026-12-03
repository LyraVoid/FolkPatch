package me.bmax.apatch.ui.screen.patches

import me.bmax.apatch.ui.component.folk.FolkIconButton

import me.bmax.apatch.ui.navigation.Route
import me.bmax.apatch.ui.theme.tokens.FolkDimens
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import me.bmax.apatch.data.backup.BackupKind
import me.bmax.apatch.data.backup.PreFlashBackup
import me.bmax.apatch.data.backup.source.ModuleInstaller
import me.bmax.apatch.ui.navigation.Navigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.KeyEventBlocker
import me.bmax.apatch.ui.component.folk.FolkScaffold
import me.bmax.apatch.ui.component.folk.FolkTitleStyle
import me.bmax.apatch.ui.theme.tokens.FolkMotion
import me.bmax.apatch.util.getFileNameFromUri
import me.bmax.apatch.util.getSafeDownloadsDir
import me.bmax.apatch.util.installModule
import androidx.core.net.toUri
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import me.bmax.apatch.util.reboot
import me.bmax.apatch.util.ui.LocalSnackbarHost
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import me.bmax.apatch.core.ui.R as CoreR

enum class MODULE_TYPE {
    KPM, APM
}

/** Every zip this install run covers: the primary [uri] followed by the rest of the selection. */
private fun Route.Install.installTargets(): List<Uri> =
    (listOf(uri) + targetUris).map(String::toUri)

private fun Uri.fileName(): String =
    lastPathSegment?.substringAfterLast('/')?.takeIf(String::isNotBlank) ?: toString()

@Composable
fun InstallScreen(navigator: Navigator, route: Route.Install) {
    val type = route.moduleType
    val targets = remember(route) { route.installTargets() }
    var text by rememberSaveable { mutableStateOf("") }
    // Set once this screen has started its install run so a recomposition or restored entry
    // never installs the same selection twice.
    var executed by rememberSaveable { mutableStateOf(false) }
    val displayBuffer = remember { StringBuffer() }
    val fullLogBuffer = remember { StringBuffer() }
    var showFloatAction by rememberSaveable { mutableStateOf(false) }

    val clearScreenSequence = "\u001B[H\u001B[J"

    /**
     * Append a line to the display buffer, truncating to the last 100K chars so the
     * saveable [text] state never exceeds the Binder transaction limit and triggers
     * TransactionTooLargeException on large module install logs. The full, untruncated
     * log is kept in [fullLogBuffer] for saving to a file.
     */
    fun appendDisplay(line: String) {
        if (line.startsWith(clearScreenSequence)) { // clear command
            displayBuffer.setLength(0)
            displayBuffer.append(line.removePrefix(clearScreenSequence))
        } else {
            displayBuffer.append(line)
            val len = displayBuffer.length
            if (len > 100_000) {
                displayBuffer.delete(0, len - 100_000)
            }
        }
    }

    fun appendLog(line: String) {
        fullLogBuffer.append(line.removePrefix(clearScreenSequence)).append("\n")
    }

    val snackBarHost = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(Unit) {
        lifecycle.withResumed { }
        if (navigator.current != route) return@LaunchedEffect
        if (executed) return@LaunchedEffect
        executed = true

        if (!me.bmax.apatch.ui.component.security.AppAuthGate.require(
                me.bmax.apatch.data.security.SecurityTarget.MODULE_INSTALL
            )
        ) {
            navigator.popBackStack()
            return@LaunchedEffect
        }

        val updaterJob = launch {
            while (true) {
                kotlinx.coroutines.delay(100)
                val newText = displayBuffer.toString()
                if (text.length != newText.length) {
                    text = newText
                }
            }
        }

        val installers = withContext(Dispatchers.IO) {
            stageModuleInstallers(context, targets)
        }
        try {
            PreFlashBackup().run(
                kinds = setOf(BackupKind.MODULE),
                moduleInstallers = installers,
                onLog = { appendDisplay("$it\n") },
            )
        } finally {
            installers.forEach { it.file.delete() }
        }

        // Install the whole selection back to back in the one log screen, continuing past a
        // failed zip so a single bad module cannot block the rest (APatch #1712 behaviour).
        var anySuccess = false
        withContext(Dispatchers.IO) {
            targets.forEachIndexed { position, uri ->
                val label = getFileNameFromUri(context, uri) ?: uri.fileName()
                if (targets.size > 1) {
                    appendDisplay(">>> [${position + 1}/${targets.size}] $label\n")
                    appendLog("[${position + 1}/${targets.size}] $label")
                }
                val success = try {
                    installModule(uri, type, onFinish = {}, onStdout = {
                        appendDisplay("$it\n")
                        appendLog(it)
                    }, onStderr = {
                        appendDisplay("$it\n")
                        appendLog(it)
                    }, requireDirectRead = route.external)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    appendDisplay("${error.localizedMessage ?: error.javaClass.simpleName}\n")
                    false
                }
                anySuccess = anySuccess || success
                if (targets.size > 1) {
                    val verdict = if (success) "installed" else "failed"
                    appendDisplay("<<< $label: $verdict\n")
                    appendLog("$label: $verdict")
                }
            }
        }

        updaterJob.cancel()
        val finalText = displayBuffer.toString()
        if (text.length != finalText.length) {
            text = finalText
        }
        showFloatAction = anySuccess
    }

    FolkScaffold(
        title = stringResource(R.string.apm_install),
        titleStyle = FolkTitleStyle.Flexible,
        onBack = dropUnlessResumed {
            if (route.finishOnBack) {
                activity?.finish()
            } else {
                navigator.popBackStack()
            }
        },
        actions = {
            FolkIconButton(onClick = {
                scope.launch {
                    val format = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.getDefault())
                    val date = format.format(Date())
                    val file = File(
                        getSafeDownloadsDir(context),
                        "APatch_install_${type}_log_${date}.log"
                    )
                    file.writeText(fullLogBuffer.toString())
                    snackBarHost.showSnackbar("Log saved to ${file.absolutePath}")
                }
            }) {
                Icon(
                    imageVector = Icons.Outlined.Save, contentDescription = stringResource(CoreR.string.core_action_save)
                )
            }
        },
        snackbarHostState = snackBarHost,
        floatingActionButton = {
            if (showFloatAction) {
                val reboot = stringResource(id = R.string.reboot)
                ExtendedFloatingActionButton(
                    onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                reboot()
                            }
                        }
                    },
                    icon = { Icon(Icons.Outlined.Refresh, reboot) },
                    text = { Text(text = reboot) },
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 1f),
                    contentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 1f),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize(1f)
                .padding(innerPadding)
                .verticalScroll(scrollState),
        ) {
            LaunchedEffect(text) {
                scrollState.animateScrollTo(scrollState.maxValue, animationSpec = FolkMotion.ScrollIntoView)
            }
            Text(
                modifier = Modifier.padding(FolkDimens.Size8),
                text = text,
                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                fontFamily = FontFamily.Monospace,
                lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
            )
        }
    }
}

/** Copies the selected installers into the cache so a snapshot can read them after install. */
private fun stageModuleInstallers(
    context: android.content.Context,
    uris: List<Uri>,
): List<ModuleInstaller> {
    val created = mutableListOf<File>()
    return try {
        uris.mapNotNull { uri ->
            runCatching {
                val name = getFileNameFromUri(context, uri) ?: uri.fileName()
                val file = File.createTempFile("module-installer-", ".zip", context.cacheDir)
                created += file
                try {
                    requireNotNull(context.contentResolver.openInputStream(uri)) {
                        "Cannot read module archive"
                    }.use { input -> file.outputStream().use { input.copyTo(it) } }
                    ModuleInstaller(file, originalName = name)
                } catch (t: Throwable) {
                    file.delete()
                    throw t
                }
            }.getOrNull()
        }
    } catch (t: Throwable) {
        created.forEach { it.delete() }
        emptyList()
    }
}
