package me.bmax.apatch.ui.theme

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.bmax.apatch.util.MusicManager
import me.bmax.apatch.util.SafeUriResolver
import org.json.JSONObject
import java.io.Closeable
import java.io.File
import java.util.UUID

class PreparedTheme internal constructor(
    internal val directory: File,
    internal val json: JSONObject,
    internal val files: Map<String, File>,
    val metadata: ThemeMetadata,
    val warnings: List<String>,
    val available: Set<ThemePart>,
) : Closeable {
    val resourceCount: Int get() = files.size
    val previewFile: File?
        get() = listOf(
            "background_home",
            "background_kernel",
            "background",
            "title_image",
        ).firstNotNullOfOrNull { ThemeResourcePolicy.select(it, files) }

    override fun close() {
        directory.deleteRecursively()
    }
}

internal enum class ThemeApplyPhase {
    ORIGINAL,
    RESOURCES,
    SETTINGS,
    APPLIED,
    LANGUAGE,
}

internal fun themeApplyPhases(selection: ThemeSelection): List<ThemeApplyPhase> = buildList {
    add(ThemeApplyPhase.ORIGINAL)
    add(ThemeApplyPhase.RESOURCES)
    add(ThemeApplyPhase.SETTINGS)
    add(ThemeApplyPhase.APPLIED)
    if (ThemePart.LANGUAGE in selection) add(ThemeApplyPhase.LANGUAGE)
}

object ThemeImportService {
    private val mutex = Mutex()

    suspend fun prepare(context: Context, uri: Uri): Result<PreparedTheme> = prepare(context) {
        SafeUriResolver.openInputStream(context, uri)
    }

    internal suspend fun preparePreview(context: Context, uri: Uri): Result<PreparedTheme> = prepare(context) {
        context.contentResolver.openInputStream(uri) ?: error("Cannot read theme")
    }

    private suspend fun prepare(context: Context, open: () -> java.io.InputStream): Result<PreparedTheme> {
        val directory = File(context.cacheDir, "fpt-${UUID.randomUUID()}")
        return try {
            withContext(Dispatchers.IO) {
                val (json, files) = open().use {
                    FptContainer.read(it, directory)
                }
                val original = JSONObject(json.toString())
                val warnings = ThemeValidation.validate(json, files)
                File(directory, "original.json").writeText(original.toString())
                val available = themePartsIn(
                    json,
                    files.keys.mapTo(mutableSetOf(), ::zipStem),
                    ThemeAssetRegistry.bases,
                )
                Result.success(
                    PreparedTheme(
                        directory = directory,
                        json = json,
                        files = files,
                        metadata = ThemeMetadata.read(original),
                        warnings = warnings,
                        available = available,
                    ),
                )
            }
        } catch (error: Exception) {
            directory.deleteRecursively()
            if (error is CancellationException) throw error
            Result.failure(error)
        }
    }

    suspend fun apply(
        context: Context,
        theme: PreparedTheme,
        selection: ThemeSelection = ThemeSelection.All,
    ): Result<Unit> = mutex.withLock {
        withContext(NonCancellable + Dispatchers.IO) {
            runCatching {
                val phases = themeApplyPhases(selection)
                check(phases.indexOf(ThemeApplyPhase.ORIGINAL) < phases.indexOf(ThemeApplyPhase.APPLIED))
                if (ThemeApplyPhase.LANGUAGE in phases) {
                    check(phases.indexOf(ThemeApplyPhase.APPLIED) < phases.indexOf(ThemeApplyPhase.LANGUAGE))
                }
                check(theme.directory.isDirectory) { "Prepared theme has expired" }
                val backup = File(context.cacheDir, "fpt-backup-${UUID.randomUUID()}")
                val transaction = ThemeTransaction(context, backup)
                try {
                    val appliedParts = ThemeAssetRegistry.apply(
                        context,
                        theme.json,
                        theme.files,
                        selection,
                    ).toMutableSet()
                    if (ThemePart.COLORS in selection) {
                        ThemeSettingsMapping.applyColors(theme.json)
                        appliedParts += ThemePart.COLORS
                    }
                    if (ThemePart.INTERFACE in selection) {
                        ThemeSettingsMapping.applyInterface(theme.json)
                        appliedParts += ThemePart.INTERFACE
                    }
                    BackgroundConfig.save(context)
                    if (ThemePart.LANGUAGE in selection) appliedParts += ThemePart.LANGUAGE
                    theme.metadata.save(context)

                    val passthrough = File(context.filesDir, "theme_passthrough")
                    check(!passthrough.exists() || passthrough.deleteRecursively())
                    check(passthrough.mkdirs())
                    File(theme.directory, "original.json").copyTo(File(passthrough, "theme.json"))
                    theme.files.forEach { (name, file) -> file.copyTo(File(passthrough, name)) }
                    File(passthrough, "applied.json").writeText(JSONObject().apply {
                        ThemeAssetRegistry.assets
                            .filter { themePartOf(it.base) in appliedParts }
                            .forEach { it.writeConfig(this) }
                        ThemeAssetRegistry.groups
                            .filter { it.part in appliedParts }
                            .forEach { it.writeConfig(this) }
                        if (ThemePart.COLORS in appliedParts) ThemeSettingsMapping.writeColors(this)
                        if (ThemePart.INTERFACE in appliedParts) ThemeSettingsMapping.writeInterface(this)
                        if (ThemePart.LANGUAGE in appliedParts) ThemeSettingsMapping.writeLanguage(this)
                    }.toString())
                    transaction.persist()
                    if (ThemePart.LANGUAGE in appliedParts) {
                        withContext(Dispatchers.Main) { ThemeSettingsMapping.applyLanguage(theme.json) }
                    }
                    withContext(Dispatchers.Main) { refreshTheme.postValue(true) }
                } catch (error: Exception) {
                    try {
                        transaction.rollback()
                    } catch (rollback: Exception) {
                        error.addSuppressed(rollback)
                    }
                    throw error
                } finally {
                    backup.deleteRecursively()
                    withContext(Dispatchers.Main) { MusicManager.reload() }
                }
            }
        }
    }
}
