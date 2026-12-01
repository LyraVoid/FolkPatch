package me.bmax.apatch.ui.viewmodel

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import me.bmax.apatch.R
import me.bmax.apatch.util.deletePluginConfig
import me.bmax.apatch.util.listPluginConfig
import me.bmax.apatch.util.getPluginLog
import me.bmax.apatch.util.installPlugin
import me.bmax.apatch.util.listPlugins
import me.bmax.apatch.util.runPluginCallbackWithOutput
import me.bmax.apatch.util.setPluginConfig
import me.bmax.apatch.util.setPluginState
import me.bmax.apatch.util.uninstallPlugin
import org.json.JSONArray
import org.json.JSONObject

class PluginViewModel : ViewModel() {
    companion object {
        private const val TAG = "PluginViewModel"
    }

    data class PluginConfigField(
        val key: String,
        val label: String,
        val labels: Map<String, String>,
        val type: String,
        val default: String?,
        val options: List<String>,
    )

    data class PluginQuickAction(
        val function: String,
        val label: String,
        val labels: Map<String, String>,
    )

    data class PluginInfo(
        val id: String,
        val name: String,
        val author: String,
        val version: String,
        val description: String,
        val descriptions: Map<String, String>,
        val license: String,
        val enabled: Boolean,
        val hasManifest: Boolean,
        val hasAction: Boolean,
        val quickAction: PluginQuickAction?,
        val config: List<PluginConfigField>,
        val entry: String = "",
        val callbacks: List<String> = emptyList(),
        val depends: List<String> = emptyList(),
        val error: String? = null,
    )

    var plugins by mutableStateOf<List<PluginInfo>>(emptyList())
        private set

    var isRefreshing by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var hasLoaded by mutableStateOf(false)
        private set
    var pending by mutableStateOf<Set<String>>(emptySet())
        private set
    var running by mutableStateOf<Set<String>>(emptySet())
        private set
    var notice by mutableStateOf<Int?>(null)
        private set
    var isInstalling by mutableStateOf(false)
        private set
    var configPlugin by mutableStateOf<PluginInfo?>(null)
        private set
    var configValues by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var savedConfigValues by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var configDeleted by mutableStateOf<Set<String>>(emptySet())
        private set
    var isLoadingConfig by mutableStateOf(false)
        private set
    var logPlugin by mutableStateOf<PluginInfo?>(null)
        private set
    var logText by mutableStateOf("")
        private set
    var confirmUninstall by mutableStateOf<PluginInfo?>(null)
    private var loadJob: Job? = null
    private var configJob: Job? = null

    fun clearError() { errorMessage = null }
    fun clearNotice() { notice = null }
    fun reportError(error: Throwable) { errorMessage = error.message ?: error.toString() }

    fun fetchPlugins(showIndicator: Boolean = true) {
        if (loadJob?.isActive == true || pending.isNotEmpty()) return
        isRefreshing = showIndicator
        loadJob = viewModelScope.launch {
            try {
                val raw = withContext(Dispatchers.IO) { listPlugins().trim() }
                plugins = if (raw.startsWith("[")) {
                    parseJson(raw)
                } else {
                    parsePlain(raw)
                }
                hasLoaded = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load plugins", e)
                errorMessage = e.message ?: "Failed to load plugins"
            } finally {
                isRefreshing = false
            }
        }
    }

    private fun parseJson(raw: String): List<PluginInfo> {
        val array = JSONArray(raw)
        return (0 until array.length()).mapNotNull { i ->
            val obj: JSONObject = array.getJSONObject(i)
            val id = obj.optString("id").trim()
            if (id.isEmpty()) return@mapNotNull null
            val configArray = obj.optJSONArray("config")
            val config = if (configArray == null) emptyList() else {
                (0 until configArray.length()).mapNotNull { j ->
                    val c = configArray.optJSONObject(j) ?: return@mapNotNull null
                    val optionsArray = c.optJSONArray("options")
                    val options = if (optionsArray == null) emptyList() else {
                        (0 until optionsArray.length()).mapNotNull { optionsArray.optString(it) }
                    }
                    PluginConfigField(
                        key = c.optString("key"),
                        label = c.optString("label").ifBlank { c.optString("key") },
                        labels = parseLabelsMap(c.optJSONObject("labels")),
                        type = c.optString("type", "text"),
                        default = if (c.isNull("default")) null else c.opt("default")?.toString(),
                        options = options,
                    )
                }
            }
            val quickActionObj = obj.optJSONObject("quick_action")
            val quickAction = quickActionObj?.let { q ->
                PluginQuickAction(
                    function = q.optString("function").ifBlank { "action" },
                    label = q.optString("label"),
                    labels = parseLabelsMap(q.optJSONObject("labels")),
                )
            } ?: (obj.opt("quick_action") as? String)?.let { PluginQuickAction(it, "", emptyMap()) }
            PluginInfo(
                id = id,
                name = obj.optString("name").ifBlank { id },
                author = obj.optString("author"),
                version = obj.optString("version"),
                description = obj.optString("description"),
                descriptions = parseLabelsMap(obj.optJSONObject("descriptions")),
                license = obj.optString("license"),
                enabled = obj.optBoolean("enabled", true),
                hasManifest = obj.optBoolean("has_manifest", false),
                hasAction = obj.optBoolean("has_action", false),
                quickAction = quickAction,
                config = config,
                entry = obj.optString("entry"),
                callbacks = obj.optJSONArray("callbacks")?.let { array ->
                    (0 until array.length()).map { array.getString(it) }
                } ?: if (obj.optBoolean("has_action")) listOf("action") else emptyList(),
                depends = obj.optJSONArray("depends")?.let { array ->
                    (0 until array.length()).map { array.getString(it) }
                }.orEmpty(),
                error = if (obj.isNull("error")) null else obj.optString("error").ifBlank { null },
            )
        }
    }

    private fun parseLabelsMap(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        val map = mutableMapOf<String, String>()
        obj.keys().forEach { key -> map[key] = obj.optString(key) }
        return map
    }

    private fun parsePlain(raw: String): List<PluginInfo> {
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                val parts = line.split('\t', ' ', limit = 2)
                if (parts.isEmpty()) return@mapNotNull null
                val id = parts[0].trim()
                if (id.isEmpty()) return@mapNotNull null
                val enabled = parts.getOrNull(1)?.trim().orEmpty() != "disabled"
                PluginInfo(
                    id = id,
                    name = id,
                    author = "",
                    version = "",
                    description = "",
                    descriptions = emptyMap(),
                    license = "",
                    enabled = enabled,
                    hasManifest = false,
                    hasAction = false,
                    quickAction = null,
                    config = emptyList(),
                )
            }
            .toList()
    }

    suspend fun setPluginEnabled(id: String, enabled: Boolean): Boolean {
        val success = withContext(Dispatchers.IO) { setPluginState(id, enabled) }
        if (success) {
            plugins = plugins.map { if (it.id == id) it.copy(enabled = enabled) else it }
        }
        return success
    }

    fun installPluginZip(zipPath: String): Boolean =
        installPlugin(zipPath)

    fun removePlugin(id: String): Boolean =
        uninstallPlugin(id)

    fun saveConfigValue(id: String, key: String, value: String): Boolean =
        setPluginConfig(id, key, value)

    suspend fun runCallback(id: String, function: String): Pair<Boolean, String> =
        withContext(Dispatchers.IO) { runPluginCallbackWithOutput(id, function) }

    suspend fun fetchLog(id: String): String =
        withContext(Dispatchers.IO) { getPluginLog(id) }

    private fun operate(plugin: PluginInfo, successNotice: Int, block: suspend () -> Unit) {
        if (plugin.id in pending || plugin.error != null) return
        pending = pending + plugin.id
        viewModelScope.launch {
            try {
                loadJob?.join()
                block()
                notice = successNotice
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                reportError(error)
            } finally {
                pending = pending - plugin.id
            }
        }
    }

    fun toggle(plugin: PluginInfo, enabled: Boolean) = operate(
        plugin, if (enabled) R.string.plugin_state_enabled else R.string.plugin_state_disabled,
    ) { setPluginEnabled(plugin.id, enabled) }

    fun run(plugin: PluginInfo) = operate(plugin, R.string.plugin_action_success) {
        running = running + plugin.id
        try {
            runCallback(plugin.id, plugin.quickAction?.function?.ifBlank { "action" } ?: "action")
        } finally {
            running = running - plugin.id
        }
    }

    fun uninstall() {
        val plugin = confirmUninstall ?: return
        confirmUninstall = null
        operate(plugin, R.string.plugin_uninstall_success) {
            withContext(Dispatchers.IO) { removePlugin(plugin.id) }
            plugins = plugins.filterNot { it.id == plugin.id }
        }
    }

    fun install(context: android.content.Context, uri: android.net.Uri) {
        if (isInstalling) return
        isInstalling = true
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val file = stagePluginPackage(context, uri)
                    try { installPluginZip(file.absolutePath) } finally { file.delete() }
                }
                notice = R.string.plugin_install_success
                loadJob?.join()
                fetchPlugins(false)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                reportError(error)
            } finally {
                isInstalling = false
            }
        }
    }

    fun openLog(plugin: PluginInfo) {
        viewModelScope.launch {
            try {
                val text = fetchLog(plugin.id)
                logText = text
                logPlugin = plugin
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                reportError(error)
            }
        }
    }

    fun dismissLog() {
        logPlugin = null
        logText = ""
    }

    fun openConfig(plugin: PluginInfo) {
        configJob?.cancel()
        configPlugin = plugin
        configValues = plugin.config.associate { it.key to it.default.orEmpty() }
        savedConfigValues = configValues
        configDeleted = emptySet()
        isLoadingConfig = true
        configJob = viewModelScope.launch {
            try {
                val stored = withContext(Dispatchers.IO) { listPluginConfig(plugin.id) }
                configValues = configValues + stored
                savedConfigValues = configValues
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                reportError(error)
                configPlugin = null
            } finally {
                isLoadingConfig = false
            }
        }
    }

    fun changeConfig(key: String, value: String) {
        configValues = configValues + (key to value)
        configDeleted = configDeleted - key
    }

    fun resetConfig(key: String) {
        val field = configPlugin?.config?.firstOrNull { it.key == key } ?: return
        configValues = configValues + (key to field.default.orEmpty())
        configDeleted = configDeleted + key
    }

    fun saveConfig() {
        val plugin = configPlugin ?: return
        if (isLoadingConfig) return
        val deleted = configDeleted
        val changed = configValues.filter { (key, value) -> savedConfigValues[key] != value || key in deleted }
        operate(plugin, R.string.plugin_config_saved) {
            withContext(Dispatchers.IO) {
                changed.forEach { (key, value) ->
                    if (key in deleted) deletePluginConfig(plugin.id, key)
                    else saveConfigValue(plugin.id, key, value)
                }
            }
            dismissConfig()
        }
    }

    fun dismissConfig() {
        configJob?.cancel()
        configPlugin = null
        configValues = emptyMap()
        savedConfigValues = emptyMap()
        configDeleted = emptySet()
    }
}

internal fun stagePluginPackage(context: android.content.Context, uri: android.net.Uri): java.io.File {
    val target = java.io.File.createTempFile("plugin-", ".zip", context.cacheDir)
    try {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw java.io.IOException(context.getString(R.string.plugin_install_failed))
        input.use { source -> target.outputStream().use { source.copyTo(it) } }
        return target
    } catch (error: Exception) {
        target.delete()
        throw error
    }
}
