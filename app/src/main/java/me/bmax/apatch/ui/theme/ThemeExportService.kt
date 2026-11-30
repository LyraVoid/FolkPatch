package me.bmax.apatch.ui.theme

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

object ThemeExportService {
    val DOWNLOAD_DIR = "${Environment.DIRECTORY_DOWNLOADS}/FolkPatch/Themes"

    suspend fun exportToDownloads(
        context: Context,
        metadata: ThemeMetadata,
        displayName: String,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                put(MediaStore.Downloads.RELATIVE_PATH, DOWNLOAD_DIR)
                put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(collection, values) ?: error("Cannot create export file")
            try {
                export(context, uri, metadata).getOrThrow()
            } catch (error: Exception) {
                resolver.delete(uri, null, null)
                throw error
            }
            resolver.update(
                uri,
                ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) },
                null,
                null,
            )
            uri
        }
    }

    suspend fun export(
        context: Context,
        target: Uri,
        metadata: ThemeMetadata,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val retained = File(context.filesDir, "theme_passthrough")
            val original = File(retained, "theme.json").takeIf(File::isFile)
                ?.let { JSONObject(it.readText()) }
                ?: JSONObject()
            val json = JSONObject(original.toString())
            json.remove("navIcons")
            ThemeAssetRegistry.assets.forEach { it.writeConfig(json) }
            ThemeAssetRegistry.groups.forEach { it.writeConfig(json) }
            ThemeSettingsMapping.write(json)
            metadata.write(json)

            val entries = linkedMapOf<String, File>()
            val groupedNames = buildSet {
                original.optString("musicFilename").takeIf(String::isNotBlank)?.let(::add)
                original.optString("soundEffectFilename").takeIf(String::isNotBlank)?.let(::add)
                val icons = original.optJSONObject("navIcons")
                val iterator = icons?.keys()
                while (iterator?.hasNext() == true) {
                    icons.optString(iterator.next()).takeIf(String::isNotBlank)?.let(::add)
                }
            }
            retained.listFiles()
                ?.filter {
                    it.isFile && it.name !in setOf("theme.json", "applied.json") &&
                        zipStem(it.name) !in ThemeAssetRegistry.bases &&
                        it.name !in groupedNames
                }
                ?.forEach { entries[it.name] = it }
            ThemeAssetRegistry.assets.forEach { asset ->
                asset.currentFile(context)?.let { file ->
                    val name = "${asset.base}.${file.extension.lowercase()}"
                    require(name !in entries) { "Conflicting resource name: $name" }
                    entries[name] = file
                }
            }
            ThemeAssetRegistry.groups.forEach { group ->
                group.currentFiles(context).forEach { (name, file) ->
                    require(name !in entries) { "Conflicting resource name: $name" }
                    entries[name] = file
                }
            }
            ThemeValidation.validate(JSONObject(json.toString()), entries)
            val output = context.contentResolver.openOutputStream(target)
                ?: error("Cannot write theme")
            output.use { FptContainer.write(json, entries, it) }
            metadata.save(context)
        }
    }
}
