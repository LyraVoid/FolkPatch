package me.bmax.apatch.ui.viewmodel

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import me.bmax.apatch.apApp
import me.bmax.apatch.util.FolkApiClient
import org.json.JSONArray
import android.net.Uri
import java.util.Locale

class OnlineModuleViewModel : ViewModel() {
    companion object {
        private const val TAG = "OnlineModuleViewModel"
        // Placeholder URL. User should update this.
        const val MODULES_URL = "https://folk.mysqil.com/api/modules?type=apm"
    }

    data class OnlineModule(
        val name: String,
        val version: String,
        val url: String,
        val description: String
    ) {
        internal val catalogKey = "${name.length}:$name${version.length}:$version$url"
    }

    var modules by mutableStateOf<List<OnlineModule>>(emptyList())
        private set

    private var allModules = listOf<OnlineModule>()

    var searchQuery by mutableStateOf("")
        private set

    fun onSearchQueryChange(query: String) {
        searchQuery = query
        if (query.isBlank()) {
            modules = allModules
        } else {
            modules = allModules.filter {
                it.name.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true)
            }
        }
    }

    var isRefreshing by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set
    private val downloadingModules = mutableSetOf<String>()
    
    // Track recently completed downloads to show completion messages
    private val recentlyCompletedDownloads = mutableSetOf<String>()
    var currentDownloadId by mutableStateOf<Long?>(null)
        private set

    fun fetchModules() {
        viewModelScope.launch(Dispatchers.IO) {
            isRefreshing = true
            errorMessage = null
            try {
                val locale = Locale.getDefault()
                val language = locale.language
                val lang = if (language == "zh" || language == "mgl") "zh" else "en"
                val token = me.bmax.apatch.Natives.getApiToken(apApp)
                val url = "$MODULES_URL&lang=$lang&token=$token"

                val result = FolkApiClient.fetchJson(url)
                val jsonString = result.getOrNull()
                if (jsonString != null) {
                    val jsonArray = JSONArray(jsonString)
                    val list = ArrayList<OnlineModule>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val moduleUrl = obj.optString("url")

                        // 安全校验：跳过URL无效的模块
                        if (moduleUrl.isBlank() ||
                            (!moduleUrl.startsWith("https://") && !moduleUrl.startsWith("http://"))) {
                            Log.w(TAG, "Skipping module with unsafe url: $moduleUrl")
                            continue
                        }

                        val descZh = obj.optString("description")
                        val descEn = obj.optString("description_en")
                        val finalDesc = if (lang == "zh") {
                            descZh
                        } else {
                            if (descEn.isNotEmpty()) descEn else descZh
                        }

                        list.add(
                            OnlineModule(
                                name = obj.optString("name"),
                                version = obj.optString("version"),
                                url = moduleUrl,
                                description = finalDesc
                            )
                        )
                    }
                    allModules = uniqueCatalogModules(list)
                    onSearchQueryChange(searchQuery)
                } else {
                    val exception = result.exceptionOrNull()
                    Log.e(TAG, "Failed to fetch modules: ${exception?.message}")
                    errorMessage = "Error: ${exception?.message}"
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching modules", e)
                errorMessage = "Error: ${e.message}"
            } finally {
                isRefreshing = false
            }
        }
    }
    
    fun isDownloading(moduleName: String): Boolean {
        return downloadingModules.contains(moduleName)
    }
    
    fun startDownload(moduleName: String) {
        downloadingModules.add(moduleName)
        // Remove from recently completed if it was there
        recentlyCompletedDownloads.remove(moduleName)
    }
    
    fun finishDownload(moduleName: String) {
        downloadingModules.remove(moduleName)
        recentlyCompletedDownloads.add(moduleName)
    }
    
    fun wasDownloadJustCompleted(moduleName: String): Boolean {
        return if (recentlyCompletedDownloads.contains(moduleName)) {
            recentlyCompletedDownloads.remove(moduleName)
            true
        } else {
            false
        }
    }
    
    fun handleDownloadComplete(uri: Uri) {
        // Try to determine which module completed from the URI
        val uriString = uri.toString()
        
        // Simple approach: try to match the URI with module URLs
        for (module in modules) {
            if (uriString.contains(module.name) || uriString.contains("${module.name}-${module.version}.zip")) {
                finishDownload(module.name)
                return
            }
        }
        
        // If we can't determine the module, clear all downloads as a fallback
        val currentlyDownloading = downloadingModules.toList()
        for (moduleName in currentlyDownloading) {
            finishDownload(moduleName)
        }
        
        currentDownloadId = null
    }
}

internal fun uniqueCatalogModules(modules: List<OnlineModuleViewModel.OnlineModule>) =
    modules.distinctBy { it.catalogKey }
