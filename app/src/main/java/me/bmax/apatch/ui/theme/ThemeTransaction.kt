package me.bmax.apatch.ui.theme

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.util.BottomBarIconConfig
import me.bmax.apatch.util.MusicManager
import java.io.File

internal class ThemeTransaction(private val context: Context, private val backup: File) {
    private val locales = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    private val preferenceNames = listOf(
        APApplication.SP_NAME,
        "background_settings",
        "font_settings",
        "music_settings",
        "sound_effect_settings",
        "theme_metadata",
    )
    private val preferences = preferenceNames.associateWith {
        context.getSharedPreferences(it, Context.MODE_PRIVATE).all.toMap()
    }
    private val ownedNames = setOf("music", "sound_effects", "theme_passthrough")
    private val ownedPrefixes = listOf(
        "background", "video_background", "title_image", "grid_working_card_background",
        "focus_card_", "dashboard_card_bg", "custom_font", "nav_icon_",
    )

    private fun owned(file: File): Boolean =
        file.name in ownedNames || ownedPrefixes.any { file.name.startsWith(it) }

    init {
        check(backup.mkdirs())
        try {
            context.filesDir.listFiles()?.filter(::owned)?.forEach { source ->
                check(source.copyRecursively(File(backup, source.name), overwrite = true))
            }
        } catch (error: Exception) {
            backup.deleteRecursively()
            throw error
        }
    }

    suspend fun rollback() {
        context.filesDir.listFiles()?.filter(::owned)?.forEach { check(it.deleteRecursively()) }
        backup.listFiles()?.forEach { source ->
            check(source.copyRecursively(File(context.filesDir, source.name), overwrite = true))
        }
        preferences.forEach { (name, values) ->
            val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
            values.forEach { (key, value) ->
                when (value) {
                    is String -> editor.putString(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Float -> editor.putFloat(key, value)
                    is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                }
            }
            check(editor.commit()) { "Could not restore $name" }
        }
        withContext(Dispatchers.Main) {
            AppCompatDelegate.setApplicationLocales(
                if (locales.isEmpty()) LocaleListCompat.getEmptyLocaleList()
                else LocaleListCompat.forLanguageTags(locales),
            )
            BackgroundConfig.load(context)
            FontConfig.load(context)
            MusicConfig.load(context)
            SoundEffectConfig.load(context)
            BottomBarIconConfig.notifyChanged()
            MusicManager.reload()
            refreshTheme.postValue(true)
        }
    }

    fun persist() {
        preferenceNames.forEach { name ->
            check(context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().commit()) {
                "Could not persist $name"
            }
        }
    }
}
