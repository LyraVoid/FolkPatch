package me.bmax.apatch.ui

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.core.content.IntentCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.BuildConfig
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.ConfirmDialog
import me.bmax.apatch.ui.component.rememberThemeImportRequest
import me.bmax.apatch.ui.navigation.Navigator
import me.bmax.apatch.ui.navigation.Route
import me.bmax.apatch.ui.navigation.debugRoute
import me.bmax.apatch.ui.screen.patches.MODULE_TYPE
import me.bmax.apatch.ui.screen.settings.LocalSettingsAvailability
import me.bmax.apatch.util.BiometricUtils
import me.bmax.apatch.util.getFileNameFromUri
import me.bmax.apatch.util.listModules
import me.bmax.apatch.util.ui.showToast
import org.json.JSONArray

@Composable
internal fun ExternalNavigation(activity: MainActivity, navigator: Navigator) {
    val prefs = APApplication.sharedPreferences
    val availability = LocalSettingsAvailability.current
    val ready = availability.functionsReady
    val initialized by APApplication.kpStateInitializedLiveData.observeAsState(false)
    val waiting = !initialized || availability.androidReady && availability.rootReady == null
    var confirmationUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var confirmationName by rememberSaveable { mutableStateOf("") }
    var finishOnBack by rememberSaveable { mutableStateOf(false) }
    var pendingTheme by rememberSaveable { mutableStateOf<Uri?>(null) }
    val event = activity.incomingIntents.firstOrNull()

    confirmationUri?.let { uri ->
        if (!waiting) {
            ConfirmDialog(
                title = activity.getString(R.string.apm_install_confirm_title),
                message = activity.getString(R.string.apm_install_confirm_content, confirmationName),
                onConfirm = {
                    confirmationUri = null
                    if (ready) navigator.navigate(Route.Install(uri.toString(), MODULE_TYPE.APM, external = true, finishOnBack = finishOnBack))
                    else showToast(activity, activity.getString(R.string.apm_not_installed))
                },
                onDismiss = { confirmationUri = null },
            )
        }
    }
    val importTheme = rememberThemeImportRequest(directRead = true, onDismiss = { pendingTheme = null }) { result ->
        pendingTheme = null
        showToast(activity, if (result.isSuccess) activity.getString(R.string.settings_theme_imported) else
            activity.getString(R.string.settings_theme_import_failed) + ": " + result.exceptionOrNull()?.message.orEmpty())
    }
    LaunchedEffect(pendingTheme) { pendingTheme?.let(importTheme) }

    LaunchedEffect(event, ready, waiting, confirmationUri, pendingTheme) {
        if (event == null || confirmationUri != null || pendingTheme != null) return@LaunchedEffect
        val input = runCatching { event.navigationInput() }.getOrNull()
        when {
            input is IncomingNavigation.Shortcut -> {
                if (waiting) return@LaunchedEffect
                if (input.moduleAction) {
                    if (ready && hasModuleAction(input.id)) navigator.navigate(Route.ModuleAction(input.id))
                } else if (availability.kernelReady) {
                    navigator.navigate(Route.ScriptExecution(input.id))
                }
            }
            input is IncomingNavigation.Debug -> {
                debugRoute(input.name)?.let(navigator::navigate) ?: Log.w("FolkDebugRoute", "Unknown route: ${input.name}")
            }
            input is IncomingNavigation.Files -> {
                val uris = input.uris
                val names = withContext(Dispatchers.IO) {
                    uris.map { uri ->
                        runCatching { getFileNameFromUri(activity, uri) }.getOrNull() ?: uri.lastPathSegment.orEmpty()
                    }
                }
                val readable = withContext(Dispatchers.IO) {
                    uris.all { uri ->
                        uri.scheme in setOf("content", "file") && runCatching {
                            activity.contentResolver.openInputStream(uri)?.use { true } == true
                        }.getOrDefault(false)
                    }
                }
                when {
                    !readable -> showToast(activity, activity.getString(R.string.file_picker_permission_desc))
                    uris.size == 1 && names.single().endsWith(".fpt", ignoreCase = true) -> pendingTheme = uris.single()
                    waiting -> return@LaunchedEffect
                    !ready -> showToast(activity, activity.getString(R.string.apm_not_installed))
                    names.all { it.endsWith(".zip", ignoreCase = true) } -> {
                        if (uris.size > 1) {
                            if (!prefs.getBoolean("strong_biometric", false) || !prefs.getBoolean("biometric_login", false) || BiometricUtils.authenticate(activity)) {
                                navigator.navigateToInstall(
                                    uris = uris,
                                    type = MODULE_TYPE.APM,
                                    external = true,
                                    finishOnBack = activity.coldFileEntry,
                                )
                            }
                        } else if (!prefs.getBoolean("strong_biometric", false) || !prefs.getBoolean("biometric_login", false) || BiometricUtils.authenticate(activity)) {
                            val uri = uris.single()
                            if (prefs.getBoolean("apm_install_confirm_enabled", true)) {
                                confirmationUri = uri
                                confirmationName = names.single()
                                finishOnBack = activity.coldFileEntry
                            } else {
                                navigator.navigate(Route.Install(uri.toString(), MODULE_TYPE.APM, external = true, finishOnBack = activity.coldFileEntry))
                            }
                        }
                    }
                }
            }
        }
        activity.incomingIntents.removeAt(0)
    }
}

private suspend fun hasModuleAction(id: String): Boolean {
    return try {
        val array = JSONArray(listModules())
        (0 until array.length()).any { index ->
            val module = array.getJSONObject(index)
            module.optString("id") == id && module.optBoolean("action") &&
                module.optBoolean("enabled") && !module.optBoolean("remove")
        }
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        false
    }
}

private sealed interface IncomingNavigation {
    data class Shortcut(val id: String, val moduleAction: Boolean) : IncomingNavigation
    data class Debug(val name: String) : IncomingNavigation
    data class Files(val uris: List<Uri>) : IncomingNavigation
}

private fun Intent.navigationInput(): IncomingNavigation? {
    if (action == Intent.ACTION_VIEW && getBooleanExtra("from_action_shortcut", false)) {
        return getStringExtra("apm_action_module_id")?.takeIf(String::isNotBlank)
            ?.let { IncomingNavigation.Shortcut(it, moduleAction = true) }
    }
    if (action == Intent.ACTION_VIEW && getBooleanExtra("from_script_shortcut", false)) {
        return getStringExtra("script_id")?.takeIf(String::isNotBlank)
            ?.let { IncomingNavigation.Shortcut(it, moduleAction = false) }
    }
    if (BuildConfig.DEBUG) getStringExtra("debug_route")?.let { return IncomingNavigation.Debug(it) }
    val uris = sharedUris().filterNotNull()
    return uris.takeIf { it.isNotEmpty() }?.let { IncomingNavigation.Files(it) }
}

private fun Intent.sharedUris(): List<Uri?> = when (action) {
    Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(this, Intent.EXTRA_STREAM, Uri::class.java))
    Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(this, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
    Intent.ACTION_VIEW -> listOfNotNull(data ?: IntentCompat.getParcelableArrayListExtra(this, "uris", Uri::class.java)?.firstOrNull())
    else -> listOfNotNull(IntentCompat.getParcelableArrayListExtra(this, "uris", Uri::class.java)?.firstOrNull())
}
