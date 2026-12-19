package me.bmax.apatch.ui.theme

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.sync.Mutex
import me.bmax.apatch.util.FsUtils
import org.json.JSONObject
import java.io.File

internal interface ThemeAsset {
    val base: String
    fun currentFile(context: Context): File?
    fun writeConfig(json: JSONObject)
    suspend fun apply(context: Context, json: JSONObject, file: File?)
    suspend fun reset(context: Context)
}

internal interface ThemeAssetGroup {
    val part: ThemePart
    fun writeConfig(json: JSONObject)
    fun currentFiles(context: Context): Map<String, File>
    suspend fun apply(context: Context, json: JSONObject, imported: Map<String, File>)
    suspend fun reset(context: Context)
}

internal object ThemeResourcePolicy {
    fun select(base: String, files: Map<String, File>): File? {
        val extensions = when (base) {
            "font" -> listOf("ttf", "otf")
            "video_background" -> listOf("mp4", "webm", "mkv")
            else -> listOf("jpg", "jpeg", "png", "gif", "webp")
        }
        return extensions.firstNotNullOfOrNull { files["$base.$it"] }
    }
}

internal object ThemeAssetRegistry {
    val assets: List<ThemeAsset> = listOf(
        MainBackgroundAsset,
        VideoBackgroundAsset,
        TitleImageAsset,
        GridBackgroundAsset,
        PageBackgroundAsset("background_home", BackgroundConfig::updateHomeBackgroundUri),
        PageBackgroundAsset("background_kernel", BackgroundConfig::updateKernelBackgroundUri),
        PageBackgroundAsset("background_superuser", BackgroundConfig::updateSuperuserBackgroundUri),
        PageBackgroundAsset("background_system_module", BackgroundConfig::updateSystemModuleBackgroundUri),
        PageBackgroundAsset("background_settings", BackgroundConfig::updateSettingsBackgroundUri),
    ) + focusBackgroundSlots.map { (cardId, slot) -> FocusBackgroundAsset(slot.first, slot.second, cardId) } + listOf(
        DashboardBackgroundAsset,
        FontAsset,
        HomeLayoutAsset,
    )

    val groups: List<ThemeAssetGroup> = listOf(NavIconsAsset, MusicAsset, SoundAsset)

    val bases: Set<String> get() = assets.mapTo(mutableSetOf()) { it.base }

    suspend fun apply(
        context: Context,
        json: JSONObject,
        imported: Map<String, File>,
        selection: ThemeSelection,
    ): Set<ThemePart> {
        val applied = linkedSetOf<ThemePart>()
        assets.forEach { asset ->
            val part = themePartOf(asset.base)
            if (part !in selection) return@forEach
            asset.apply(context, json, ThemeResourcePolicy.select(asset.base, imported))
            applied += part
        }
        if (ThemePart.MAIN_BACKGROUND in selection) {
            BackgroundConfig.setCustomBackgroundEnabledState(json.optBoolean("isBackgroundEnabled", false))
        }
        if (ThemePart.PAGE_BACKGROUNDS in selection) {
            BackgroundConfig.setMultiBackgroundEnabledState(
                json.optBoolean("isMultiBackgroundEnabled", false),
            )
        }
        groups.forEach { group ->
            if (group.part !in selection) return@forEach
            group.apply(context, json, imported)
            applied += group.part
        }
        return applied
    }

    suspend fun reset(context: Context) {
        assets.forEach { it.reset(context) }
        groups.forEach { it.reset(context) }
        BackgroundConfig.reset()
        BackgroundConfig.save(context)
    }
}

internal val imageExtensions = listOf("jpg", "jpeg", "png", "gif", "webp")

internal fun clearFiles(context: Context, base: String) {
    val extensions = imageExtensions + listOf("mp4", "webm", "mkv", "ttf", "otf")
    extensions.forEach { File(context.filesDir, "$base.$it").delete() }
}

internal val themeWriteMutex = Mutex()

internal fun replaceBackgroundFile(target: File, copy: (File) -> Unit) {
    val staged = File.createTempFile("${target.nameWithoutExtension}_", ".tmp", target.parentFile)
    try {
        copy(staged)
        check(staged.length() > 0) { "Empty background file" }
        FsUtils.prepareTargetFile(target)
        check(staged.renameTo(target)) { "Cannot replace ${target.name}" }
        (imageExtensions + listOf("mp4", "webm", "mkv")).forEach { ext ->
            if (ext != target.extension) FsUtils.deleteQuietly(File(target.parentFile, "${target.nameWithoutExtension}.$ext"))
        }
    } finally {
        staged.delete()
    }
}

internal fun installFile(
    context: Context,
    base: String,
    source: File,
    extensions: List<String> = imageExtensions,
): Uri? {
    val extension = source.extension.lowercase()
    if (extension !in extensions) return null
    val target = File(context.filesDir, "$base.$extension")
    replaceBackgroundFile(target) { staged ->
        source.inputStream().use { input -> staged.outputStream().use { input.copyTo(it) } }
    }
    return BackgroundManager.backgroundUri(target)
}

internal fun currentAssetFile(context: Context, base: String): File? =
    (imageExtensions + listOf("mp4", "webm", "mkv")).firstNotNullOfOrNull {
        File(context.filesDir, "$base.$it").takeIf(File::isFile)
    }

private object MainBackgroundAsset : ThemeAsset {
    override val base = "background"

    override fun currentFile(context: Context): File? =
        if (BackgroundConfig.customBackgroundUri != null) currentAssetFile(context, base) else null

    override fun writeConfig(json: JSONObject) {
        json.put("isBackgroundEnabled", BackgroundConfig.isCustomBackgroundEnabled)
        json.put("backgroundOpacity", BackgroundConfig.customBackgroundOpacity.toDouble())
        json.put("backgroundBlur", BackgroundConfig.customBackgroundBlur.toDouble())
        json.put("backgroundDim", BackgroundConfig.customBackgroundDim.toDouble())
        json.put("isDualBackgroundDimEnabled", BackgroundConfig.isDualBackgroundDimEnabled)
        json.put("backgroundDayDim", BackgroundConfig.customBackgroundDayDim.toDouble())
        json.put("backgroundNightDim", BackgroundConfig.customBackgroundNightDim.toDouble())
        json.put("isMultiBackgroundEnabled", BackgroundConfig.isMultiBackgroundEnabled)
    }

    override suspend fun apply(context: Context, json: JSONObject, file: File?) {
        val enabled = json.optBoolean("isBackgroundEnabled", false)
        val uri = file?.takeIf { enabled }?.let { installFile(context, base, it) }
        BackgroundConfig.updateCustomBackgroundUri(uri?.toString())
        BackgroundConfig.setCustomBackgroundEnabledState(enabled && uri != null)
        BackgroundConfig.setCustomBackgroundOpacityValue(
            json.optDouble("backgroundOpacity", 0.5).toFloat(),
        )
        BackgroundConfig.setCustomBackgroundBlurValue(
            json.optDouble("backgroundBlur", 0.2).toFloat(),
        )
        val dim = json.backgroundDim()
        BackgroundConfig.setCustomBackgroundDimValue(dim.single)
        BackgroundConfig.setDualBackgroundDimEnabledState(dim.dual)
        BackgroundConfig.setCustomBackgroundDayDimValue(dim.day)
        BackgroundConfig.setCustomBackgroundNightDimValue(dim.night)
    }

    override suspend fun reset(context: Context) {
        BackgroundManager.clearCustomBackground(context)
    }
}

internal fun JSONObject.backgroundDim(): DayNightValue {
    val fallback = optDouble("backgroundDim", 0.0)
    return dayNightValue("backgroundDim", "isDualBackgroundDimEnabled", "backgroundDayDim", "backgroundNightDim",
        fallback, dualDefault = true)
}

private object VideoBackgroundAsset : ThemeAsset {
    override val base = "video_background"

    override fun currentFile(context: Context): File? = currentAssetFile(context, base)

    override fun writeConfig(json: JSONObject) {
        json.put("isVideoBackgroundEnabled", BackgroundConfig.isVideoBackgroundEnabled)
        json.put("videoVolume", BackgroundConfig.videoVolume.toDouble())
    }

    override suspend fun apply(context: Context, json: JSONObject, file: File?) {
        val enabled = json.optBoolean("isVideoBackgroundEnabled", false)
        if (enabled && file != null) {
            installFile(context, base, file, listOf("mp4", "webm", "mkv"))
                ?.let { BackgroundConfig.updateVideoBackgroundUri(it.toString()) }
        }
        BackgroundConfig.setVideoBackgroundEnabledState(enabled)
        BackgroundConfig.setVideoVolumeValue(json.optDouble("videoVolume", 0.0).toFloat())
    }

    override suspend fun reset(context: Context) {
        BackgroundManager.clearVideoBackground(context)
        BackgroundConfig.setVideoVolumeValue(0f)
    }
}

private object TitleImageAsset : ThemeAsset {
    override val base = "title_image"

    override fun currentFile(context: Context): File? = currentAssetFile(context, base)

    override fun writeConfig(json: JSONObject) {
        json.put("isAdvancedTitleStyleEnabled", BackgroundConfig.isAdvancedTitleStyleEnabled)
        json.put("titleImageDayOpacity", BackgroundConfig.titleImageDayOpacity.toDouble())
        json.put("titleImageNightOpacity", BackgroundConfig.titleImageNightOpacity.toDouble())
        json.put("titleImageDim", BackgroundConfig.titleImageDim.toDouble())
        json.put("titleImageOffsetX", BackgroundConfig.titleImageOffsetX.toDouble())
    }

    override suspend fun apply(context: Context, json: JSONObject, file: File?) {
        val enabled = json.optBoolean("isAdvancedTitleStyleEnabled", false)
        if (enabled && file != null) {
            installFile(context, base, file)
                ?.let { BackgroundConfig.updateTitleImageUri(it.toString()) }
        } else if (!enabled) {
            clearFiles(context, base)
            BackgroundConfig.updateTitleImageUri(null)
        }
        BackgroundConfig.setAdvancedTitleStyleEnabledState(enabled)
        BackgroundConfig.setTitleImageDayOpacityValue(
            json.optDouble("titleImageDayOpacity", 1.0).toFloat(),
        )
        BackgroundConfig.setTitleImageNightOpacityValue(
            json.optDouble("titleImageNightOpacity", 1.0).toFloat(),
        )
        BackgroundConfig.setTitleImageDimValue(json.optDouble("titleImageDim", 0.0).toFloat())
        BackgroundConfig.setTitleImageOffsetXValue(
            json.optDouble("titleImageOffsetX", 0.0).toFloat(),
        )
    }

    override suspend fun reset(context: Context) {
        BackgroundManager.clearTitleImage(context)
    }
}

private object GridBackgroundAsset : ThemeAsset {
    override val base = "grid_working_card_background"

    override fun currentFile(context: Context): File? = currentAssetFile(context, base)

    override fun writeConfig(json: JSONObject) {
        json.put("isGridWorkingCardBackgroundEnabled", BackgroundConfig.isGridWorkingCardBackgroundEnabled)
        json.put("gridWorkingCardBackgroundOpacity", BackgroundConfig.gridWorkingCardBackgroundOpacity.toDouble())
        json.put("isGridDualOpacityEnabled", BackgroundConfig.isGridDualOpacityEnabled)
        json.put("gridWorkingCardBackgroundDayOpacity", BackgroundConfig.gridWorkingCardBackgroundDayOpacity.toDouble())
        json.put("gridWorkingCardBackgroundNightOpacity", BackgroundConfig.gridWorkingCardBackgroundNightOpacity.toDouble())
        json.put("gridWorkingCardBackgroundDim", BackgroundConfig.gridWorkingCardBackgroundDim.toDouble())
        json.put("isGridWorkingCardCheckHidden", BackgroundConfig.isGridWorkingCardCheckHidden)
        json.put("isGridWorkingCardTextHidden", BackgroundConfig.isGridWorkingCardTextHidden)
        json.put("isGridWorkingCardModeHidden", BackgroundConfig.isGridWorkingCardModeHidden)
        json.put("isListWorkingCardModeHidden", BackgroundConfig.isListWorkingCardModeHidden)
    }

    override suspend fun apply(context: Context, json: JSONObject, file: File?) {
        val enabled = json.optBoolean("isGridWorkingCardBackgroundEnabled", false)
        if (enabled && file != null) {
            installFile(context, base, file)
                ?.let { BackgroundConfig.updateGridWorkingCardBackgroundUri(it.toString()) }
        } else if (!enabled) {
            clearFiles(context, base)
            BackgroundConfig.updateGridWorkingCardBackgroundUri(null)
        }
        BackgroundConfig.setGridWorkingCardBackgroundEnabledState(enabled)
        val opacity = json.gridOpacity()
        BackgroundConfig.setGridWorkingCardBackgroundOpacityValue(opacity.single)
        BackgroundConfig.setGridDualOpacityEnabledState(opacity.dual)
        BackgroundConfig.setGridWorkingCardBackgroundDayOpacityValue(opacity.day)
        BackgroundConfig.setGridWorkingCardBackgroundNightOpacityValue(opacity.night)
        BackgroundConfig.setGridWorkingCardBackgroundDimValue(
            json.optDouble("gridWorkingCardBackgroundDim", 0.3).toFloat(),
        )
        BackgroundConfig.setGridWorkingCardCheckHiddenState(
            json.optBoolean("isGridWorkingCardCheckHidden", false),
        )
        BackgroundConfig.setGridWorkingCardTextHiddenState(
            json.optBoolean("isGridWorkingCardTextHidden", false),
        )
        BackgroundConfig.setGridWorkingCardModeHiddenState(
            json.optBoolean("isGridWorkingCardModeHidden", false),
        )
        BackgroundConfig.setListWorkingCardModeHiddenState(
            json.optBoolean("isListWorkingCardModeHidden", false),
        )
    }

    override suspend fun reset(context: Context) {
        BackgroundManager.clearGridWorkingCardBackground(context)
    }
}

internal class PageBackgroundAsset(
    override val base: String,
    private val updateUri: (String?) -> Unit,
) : ThemeAsset {
    override fun currentFile(context: Context): File? =
        if (BackgroundConfig.isMultiBackgroundEnabled) currentAssetFile(context, base) else null

    override fun writeConfig(json: JSONObject) {
        json.put("isMultiBackgroundEnabled", BackgroundConfig.isMultiBackgroundEnabled)
    }

    override suspend fun apply(context: Context, json: JSONObject, file: File?) {
        if (!json.optBoolean("isMultiBackgroundEnabled")) return
        val uri = file?.let { installFile(context, base, it) }
        if (uri == null) clearFiles(context, base)
        updateUri(uri?.toString())
    }

    override suspend fun reset(context: Context) {
        clearFiles(context, base)
        updateUri(null)
    }
}
