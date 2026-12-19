package me.bmax.apatch.ui.theme

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.bmax.apatch.util.MusicManager
import org.json.JSONObject
import java.io.File

object ThemeManager {
    val refreshTheme = me.bmax.apatch.ui.theme.refreshTheme

    suspend fun exportTheme(context: Context, uri: Uri, metadata: ThemeMetadata): Boolean =
        ThemeExportService.export(context, uri, metadata).isSuccess

    suspend fun exportThemeToDownloads(
        context: Context,
        metadata: ThemeMetadata,
        displayName: String,
    ): Result<Uri> = ThemeExportService.exportToDownloads(context, metadata, displayName)

    fun exportLocationLabel(): String = ThemeExportService.DOWNLOAD_DIR

    suspend fun readThemeMetadata(context: Context, uri: Uri): ThemeMetadata? =
        ThemeImportService.prepare(context, uri).getOrNull()?.use { it.metadata }

    internal suspend fun readThemeAppearance(context: Context, uri: Uri): ThemeAppearance? =
        ThemeImportService.prepare(context, uri).getOrNull()?.use { theme ->
            ThemeAppearance(
                customColor = themeSeed(theme.json),
                colorGenerationMode = theme.json.optString("colorGenerationMode", "custom"),
                colorStandard = theme.json.optString("colorStandard", "M3E_2025"),
                colorStyle = theme.json.optString("colorStyle", "TONAL_SPOT"),
                darkTheme = theme.json.optBoolean("nightModeEnabled", false) &&
                    !theme.json.optBoolean("nightModeFollowSys", true),
            )
        }

    suspend fun importTheme(context: Context, uri: Uri): Boolean {
        val prepared = ThemeImportService.prepare(context, uri).getOrNull() ?: return false
        return prepared.use { ThemeImportService.apply(context, it).isSuccess }
    }

    suspend fun resetTheme(context: Context): Boolean = runCatching {
        themeWriteMutex.withLock {
            ThemeAssetRegistry.reset(context)
            ThemeSettingsMapping.reset()
            withContext(Dispatchers.Main) { MusicManager.reload() }
            refreshTheme.postValue(true)
            withContext(Dispatchers.Main) { ThemeLanguage.setTags("") }
        }
    }.isSuccess

    internal fun exportMetadata(context: Context): ThemeMetadata =
        ThemeMetadata.current(context).let {
            if (it.name.isNotBlank()) it
            else ThemeMetadata(name = "FolkPatch Theme", author = "", version = "1")
        }

    internal fun originalJson(directory: File): JSONObject = JSONObject(
        File(directory, "original.json").readText(),
    )

    data class ThemeAppearance(
        val customColor: String,
        val colorGenerationMode: String,
        val colorStandard: String,
        val colorStyle: String,
        val darkTheme: Boolean,
    )
}
