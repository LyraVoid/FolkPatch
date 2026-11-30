package me.bmax.apatch.ui.viewmodel

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.Natives
import me.bmax.apatch.apApp
import me.bmax.apatch.data.themestore.DownloadProgress
import me.bmax.apatch.data.themestore.DownloadStatus
import me.bmax.apatch.data.themestore.LocalTheme
import me.bmax.apatch.data.themestore.RemoteTheme
import me.bmax.apatch.data.themestore.normalizeStoreUrl
import me.bmax.apatch.util.FolkApiClient
import me.bmax.apatch.util.ThemeDownloader
import org.json.JSONArray
import org.json.JSONObject

class ThemeStoreViewModel(private val context: Context) : ViewModel() {
    private val themeDownloader = ThemeDownloader(context)
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var themeStoreMode by mutableStateOf(
        APApplication.sharedPreferences.getString(KEY_THEME_MODE, "") ?: "",
    )
        private set

    val isCompatMode: Boolean
        get() = themeStoreMode == THEME_MODE_COMPAT

    private var allThemes: List<RemoteTheme> = emptyList()
    var themes by mutableStateOf<List<RemoteTheme>>(emptyList())
        private set
    var searchQuery by mutableStateOf("")
        private set
    var filterAuthor by mutableStateOf("")
        private set
    var filterSource by mutableStateOf(SOURCE_ALL)
        private set
    var filterTypePhone by mutableStateOf(true)
        private set
    var filterTypeTablet by mutableStateOf(true)
        private set
    var localThemes by mutableStateOf<List<LocalTheme>>(emptyList())
        private set
    var localSearchQuery by mutableStateOf("")
        private set
    var isRefreshing by mutableStateOf(false)
        private set
    var isRefreshingLocal by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    private val downloadJobs = mutableMapOf<String, Job>()
    val downloadProgress: StateFlow<Map<String, DownloadProgress>> = themeDownloader.downloadProgress

    val filteredLocalThemes: List<LocalTheme>
        get() = if (localSearchQuery.isBlank()) {
            localThemes
        } else {
            localThemes.filter { it.matches(localSearchQuery) }
        }

    init {
        loadLocalThemes()
        fetchThemes()
    }

    fun syncThemeStoreMode() {
        themeStoreMode = APApplication.sharedPreferences.getString(KEY_THEME_MODE, "") ?: ""
    }

    fun updateThemeStoreMode(mode: String) {
        APApplication.sharedPreferences.edit().putString(KEY_THEME_MODE, mode).apply()
        themeStoreMode = mode
    }

    fun refresh() {
        fetchThemes()
    }

    fun fetchThemes() {
        loadLocalThemes()
        viewModelScope.launch {
            isRefreshing = true
            errorMessage = null
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val token = Natives.getApiToken(apApp)
                    val url = if (THEMES_URL.contains('?')) "$THEMES_URL&token=$token"
                    else "$THEMES_URL?token=$token"
                    parseThemes(FolkApiClient.fetchJson(url).getOrThrow())
                }
            }
            result.onSuccess {
                allThemes = it
                applyFilters()
            }.onFailure {
                errorMessage = it.message ?: it::class.java.simpleName
            }
            isRefreshing = false
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery = query
        applyFilters()
    }

    fun updateFilters(
        author: String = filterAuthor,
        source: String = filterSource,
        phone: Boolean = filterTypePhone,
        tablet: Boolean = filterTypeTablet,
    ) {
        filterAuthor = author
        filterSource = source
        filterTypePhone = phone
        filterTypeTablet = tablet
        applyFilters()
    }

    fun onLocalSearchQueryChange(query: String) {
        localSearchQuery = query
    }

    fun startDownload(theme: RemoteTheme) {
        val id = theme.id
        if (downloadJobs.containsKey(id) || isThemeDownloaded(id)) return
        downloadJobs[id] = viewModelScope.launch {
            try {
                themeDownloader.downloadTheme(theme).collect { progress ->
                    if (progress.status == DownloadStatus.COMPLETED) addLocalTheme(theme)
                }
            } finally {
                downloadJobs.remove(id)
            }
        }
    }

    fun cancelDownload(id: String) {
        downloadJobs.remove(id)?.cancel()
        viewModelScope.launch { themeDownloader.cancelDownload(id) }
    }

    fun pauseDownload(id: String) {
        themeDownloader.pauseDownload(id)
    }

    fun getDownloadProgress(id: String): DownloadProgress? = themeDownloader.getProgress(id)

    fun isThemeDownloaded(id: String): Boolean = localThemes.any { it.id == id }

    fun isThemeDownloading(id: String): Boolean = downloadJobs.containsKey(id)

    fun deleteTheme(theme: LocalTheme, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val deleted = withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(theme.localPath)
                    val directory = file.parentFile
                    if (directory != null) directory.deleteRecursively() else file.delete()
                }.getOrDefault(false)
            }
            if (deleted) {
                localThemes = localThemes.filterNot { it.id == theme.id }
                saveDownloadedThemes()
            }
            onResult(deleted)
        }
    }

    fun loadLocalThemes() {
        viewModelScope.launch {
            isRefreshingLocal = true
            try {
                localThemes = withContext(Dispatchers.IO) { scanLocalThemes() }
                saveDownloadedThemes()
            } finally {
                isRefreshingLocal = false
            }
        }
    }

    private fun applyFilters() {
        val query = searchQuery.trim()
        themes = allThemes.filter { theme ->
            val matchesQuery = query.isEmpty() ||
                theme.name.contains(query, ignoreCase = true) ||
                theme.author.contains(query, ignoreCase = true) ||
                theme.description.contains(query, ignoreCase = true)
            val matchesAuthor = filterAuthor.isBlank() ||
                theme.author.contains(filterAuthor, ignoreCase = true)
            val matchesSource = when (filterSource) {
                SOURCE_OFFICIAL -> theme.source == SOURCE_OFFICIAL
                SOURCE_THIRD_PARTY -> theme.source != SOURCE_OFFICIAL
                else -> true
            }
            val matchesType = (filterTypePhone && theme.type == TYPE_PHONE) ||
                (filterTypeTablet && theme.type == TYPE_TABLET)
            matchesQuery && matchesAuthor && matchesSource && matchesType
        }
    }

    private fun scanLocalThemes(): List<LocalTheme> {
        val themesDir = themeDownloader.getThemesDir()
        if (!themesDir.exists()) return emptyList()
        val result = mutableListOf<LocalTheme>()
        themesDir.listFiles()?.forEach { authorDir ->
            if (!authorDir.isDirectory) return@forEach
            authorDir.listFiles()?.forEach { themeDir ->
                if (!themeDir.isDirectory) return@forEach
                val themeFile = themeDir.listFiles()
                    ?.firstOrNull { it.isFile && it.extension.equals("fpt", true) }
                    ?: return@forEach
                val previewFile = File(themeDir, PREVIEW_FILE_NAME)
                result += readLocalTheme(
                    themeFile = themeFile,
                    previewFile = previewFile.takeIf(File::exists),
                    author = authorDir.name,
                )
            }
        }
        return result.distinctBy(LocalTheme::id)
    }

    private fun readLocalTheme(themeFile: File, previewFile: File?, author: String): LocalTheme {
        val name = themeFile.nameWithoutExtension
        val metaFile = File(themeFile.parentFile, META_FILE_NAME)
        if (metaFile.exists()) {
            runCatching {
                val json = JSONObject(metaFile.readText())
                return LocalTheme(
                    id = json.optString("id", "${author}_$name"),
                    name = json.optString("name", name),
                    author = json.optString("author", author),
                    description = json.optString("description", ""),
                    version = json.optString("version", "unknown"),
                    previewUrl = normalizeStoreUrl(json.optString("previewUrl", "")),
                    downloadUrl = normalizeStoreUrl(json.optString("downloadUrl", "")),
                    type = json.optString("type", TYPE_PHONE),
                    source = json.optString("source", SOURCE_THIRD_PARTY),
                    localPath = themeFile.absolutePath,
                    previewImagePath = previewFile?.absolutePath ?: "",
                )
            }
        }
        return LocalTheme(
            id = "${author}_$name",
            name = name,
            author = author,
            description = "",
            version = "unknown",
            previewUrl = "",
            downloadUrl = "",
            type = TYPE_PHONE,
            source = SOURCE_THIRD_PARTY,
            localPath = themeFile.absolutePath,
            previewImagePath = previewFile?.absolutePath ?: "",
        )
    }

    private fun addLocalTheme(remoteTheme: RemoteTheme) {
        val file = themeDownloader.getThemeFilePath(remoteTheme.author, remoteTheme.name)
        val preview = themeDownloader.getPreviewImagePath(remoteTheme.author, remoteTheme.name)
        val local = LocalTheme(
            id = remoteTheme.id,
            name = remoteTheme.name,
            author = remoteTheme.author,
            description = remoteTheme.description,
            version = remoteTheme.version,
            previewUrl = remoteTheme.previewUrl,
            downloadUrl = remoteTheme.downloadUrl,
            type = remoteTheme.type,
            source = remoteTheme.source,
            localPath = file.absolutePath,
            previewImagePath = preview.takeIf(File::exists)?.absolutePath.orEmpty(),
        )
        localThemes = localThemes.filterNot { it.id == local.id } + local
        saveDownloadedThemes()
    }

    private fun saveDownloadedThemes() {
        prefs.edit()
            .putStringSet(KEY_DOWNLOADED_THEMES, localThemes.mapTo(mutableSetOf(), LocalTheme::id))
            .apply()
    }

    private fun parseThemes(body: String): List<RemoteTheme> {
        val array = JSONArray(body)
        val result = LinkedHashMap<String, RemoteTheme>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val id = item.optString("id", "").trim()
            if (id.isEmpty() || result.containsKey(id)) continue
            val downloadUrl = normalizeStoreUrl(item.optString("download_url", ""))
            if (downloadUrl.isBlank() || !themeDownloader.isSafeDownloadUrl(downloadUrl)) continue
            result[id] = RemoteTheme(
                id = id,
                name = item.optString("name", ""),
                author = item.optString("author", ""),
                description = item.optString("description", ""),
                version = item.optString("version", ""),
                previewUrl = normalizeStoreUrl(item.optString("preview_url", "")),
                downloadUrl = downloadUrl,
                type = item.optString("type", TYPE_PHONE),
                source = item.optString("source", SOURCE_THIRD_PARTY),
            )
        }
        return result.values.toList()
    }

    private fun LocalTheme.matches(query: String): Boolean =
        name.contains(query, ignoreCase = true) ||
            author.contains(query, ignoreCase = true) ||
            description.contains(query, ignoreCase = true)

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ThemeStoreViewModel::class.java)) {
                return ThemeStoreViewModel(context.applicationContext) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }

    companion object {
        private const val THEMES_URL = "https://folk.mysqil.com/api/themes"
        private const val PREFS_NAME = "theme_store"
        private const val KEY_DOWNLOADED_THEMES = "downloaded_themes"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val PREVIEW_FILE_NAME = "Theme.webp"
        private const val META_FILE_NAME = "theme_meta.json"
        private const val THEME_MODE_COMPAT = "compat"

        const val SOURCE_ALL = "all"
        const val SOURCE_OFFICIAL = "official"
        const val SOURCE_THIRD_PARTY = "third_party"
        const val TYPE_PHONE = "phone"
        const val TYPE_TABLET = "tablet"
    }
}
