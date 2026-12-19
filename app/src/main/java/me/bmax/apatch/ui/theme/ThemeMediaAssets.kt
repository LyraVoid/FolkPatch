package me.bmax.apatch.ui.theme

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.bmax.apatch.util.BottomBarIconConfig
import me.bmax.apatch.util.MusicManager
import org.json.JSONObject
import java.io.File

internal object NavIconsAsset : ThemeAssetGroup {
    override val part = ThemePart.NAV_ICONS
    private val destinations = listOf("Home", "KModule", "SuperUser", "AModule", "Settings")

    override fun writeConfig(json: JSONObject) {
        json.put("navIconCustomEnabled", BottomBarIconConfig.isEnabled)
        json.remove("navIcons")
        if (!BottomBarIconConfig.isEnabled) return
        val icons = JSONObject()
        destinations.forEach { destination ->
            if (BottomBarIconConfig.hasCustomIcon(destination)) {
                icons.put(destination, "nav_icon_$destination.png")
            }
        }
        if (icons.length() > 0) json.put("navIcons", icons)
    }

    override fun currentFiles(context: Context): Map<String, File> = buildMap {
        if (!BottomBarIconConfig.isEnabled) return@buildMap
        destinations.forEach { destination ->
            File(context.filesDir, "nav_icon_$destination.png")
                .takeIf { it.isFile && it.length() > 0L }
                ?.let { put(it.name, it) }
        }
    }

    override suspend fun apply(context: Context, json: JSONObject, imported: Map<String, File>) {
        val enabled = json.optBoolean("navIconCustomEnabled", false)
        if (!enabled) {
            BottomBarIconConfig.resetAll()
            destinations.forEach { File(context.filesDir, "nav_icon_$it.png").delete() }
            return
        }
        val icons = json.optJSONObject("navIcons")
        destinations.forEach { destination ->
            val source = icons?.optString(destination).orEmpty().let(imported::get)
            if (source != null) {
                val target = File(context.filesDir, "nav_icon_$destination.png")
                source.copyTo(target, overwrite = true)
                BottomBarIconConfig.setCustomIconUri(destination, Uri.fromFile(target).toString())
            }
        }
        BottomBarIconConfig.isEnabled = true
        BottomBarIconConfig.notifyChanged()
    }

    override suspend fun reset(context: Context) {
        BottomBarIconConfig.resetAll()
        destinations.forEach { File(context.filesDir, "nav_icon_$it.png").delete() }
    }
}

internal object MusicAsset : ThemeAssetGroup {
    override val part = ThemePart.MUSIC

    override fun writeConfig(json: JSONObject) {
        json.put("isMusicEnabled", MusicConfig.isMusicEnabled)
        json.put("musicFilename", MusicConfig.musicFilename ?: "")
        json.put("musicVolume", MusicConfig.volume.toDouble())
        json.put("isAutoPlayEnabled", MusicConfig.isAutoPlayEnabled)
        json.put("isLoopingEnabled", MusicConfig.isLoopingEnabled)
    }

    override fun currentFiles(context: Context): Map<String, File> =
        MusicConfig.getMusicFile(context)?.takeIf { MusicConfig.isMusicEnabled }
            ?.let { mapOf(it.name to it) } ?: emptyMap()

    override suspend fun apply(context: Context, json: JSONObject, imported: Map<String, File>) {
        val enabled = json.optBoolean("isMusicEnabled", false)
        val name = json.optString("musicFilename")
        val source = imported[name].takeIf { enabled }
        val target = source?.let {
            File(MusicConfig.getMusicDir(context), it.name).also { target ->
                it.copyTo(target, overwrite = true)
            }
        }
        withContext(Dispatchers.Main) {
            MusicManager.stop()
            MusicConfig.getMusicFile(context)?.takeIf { it != target }?.delete()
            MusicConfig.setMusicFilenameValue(target?.name)
            MusicConfig.setMusicEnabledState(enabled && target != null)
            MusicConfig.setVolumeValue(json.optDouble("musicVolume", 1.0).toFloat().coerceIn(0f, 1f))
            MusicConfig.setAutoPlayEnabledState(json.optBoolean("isAutoPlayEnabled", false))
            MusicConfig.setLoopingEnabledState(json.optBoolean("isLoopingEnabled", false))
            MusicConfig.save(context)
            MusicManager.reload()
        }
    }

    override suspend fun reset(context: Context) {
        MusicConfig.clearMusic(context)
        MusicConfig.setVolumeValue(1f)
        MusicConfig.setAutoPlayEnabledState(false)
        MusicConfig.setLoopingEnabledState(false)
        MusicConfig.save(context)
    }
}

internal object SoundAsset : ThemeAssetGroup {
    override val part = ThemePart.SOUND

    override fun writeConfig(json: JSONObject) {
        json.put("isSoundEffectEnabled", SoundEffectConfig.isSoundEffectEnabled)
        json.put("soundEffectFilename", SoundEffectConfig.soundEffectFilename ?: "")
        json.put("soundEffectScope", SoundEffectConfig.scope)
    }

    override fun currentFiles(context: Context): Map<String, File> =
        SoundEffectConfig.getSoundEffectFile(context)?.takeIf {
            SoundEffectConfig.isSoundEffectEnabled && it.isFile
        }?.let { mapOf(it.name to it) } ?: emptyMap()

    override suspend fun apply(context: Context, json: JSONObject, imported: Map<String, File>) {
        val enabled = json.optBoolean("isSoundEffectEnabled", false)
        val source = imported[json.optString("soundEffectFilename")].takeIf { enabled }
        SoundEffectConfig.clearSoundEffect(context)
        val target = source?.let {
            File(SoundEffectConfig.getSoundEffectDir(context), it.name).also { target ->
                it.copyTo(target, overwrite = true)
            }
        }
        SoundEffectConfig.setFilenameValue(target?.name)
        SoundEffectConfig.setEnabledState(enabled && target != null)
        SoundEffectConfig.setSourceTypeValue(SoundEffectConfig.SOURCE_TYPE_LOCAL)
        SoundEffectConfig.setScopeValue(
            json.optString("soundEffectScope", SoundEffectConfig.SCOPE_GLOBAL),
        )
        SoundEffectConfig.save(context)
    }

    override suspend fun reset(context: Context) {
        SoundEffectConfig.clearSoundEffect(context)
        SoundEffectConfig.clearStartupSound(context)
        SoundEffectConfig.setScopeValue(SoundEffectConfig.SCOPE_GLOBAL)
        SoundEffectConfig.setSourceTypeValue(SoundEffectConfig.SOURCE_TYPE_LOCAL)
        SoundEffectConfig.setPresetNameValue(SoundEffectConfig.PRESETS[0])
        SoundEffectConfig.save(context)
    }
}
