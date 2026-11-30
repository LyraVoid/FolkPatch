package me.bmax.apatch.ui.theme

import android.content.Context
import android.net.Uri
import me.bmax.apatch.APApplication
import org.json.JSONObject
import java.io.File

internal class FocusBackgroundAsset(
    override val base: String,
    private val presenceKey: String,
    private val cardId: String,
) : ThemeAsset {
    override fun currentFile(context: Context): File? = currentAssetFile(context, base)

    override fun writeConfig(json: JSONObject) {
        json.put(presenceKey, BackgroundConfig.getFocusCardBgUri(cardId) != null)
        json.put("isFocusCardBackgroundEnabled", BackgroundConfig.isFocusCardBackgroundEnabled)
        json.put("focusCardBgDim", BackgroundConfig.focusCardBgDim.toDouble())
        json.put("isFocusCardDualDimEnabled", BackgroundConfig.isFocusCardDualDimEnabled)
        json.put("focusCardBgDayDim", BackgroundConfig.focusCardBgDayDim.toDouble())
        json.put("focusCardBgNightDim", BackgroundConfig.focusCardBgNightDim.toDouble())
        json.put("isFocusCardDualOpacityEnabled", BackgroundConfig.isFocusCardDualOpacityEnabled)
        json.put("focusCardBgOpacity", BackgroundConfig.focusCardBgOpacity.toDouble())
        json.put("focusCardBgDayOpacity", BackgroundConfig.focusCardBgDayOpacity.toDouble())
        json.put("focusCardBgNightOpacity", BackgroundConfig.focusCardBgNightOpacity.toDouble())
    }

    override suspend fun apply(context: Context, json: JSONObject, file: File?) {
        val wantsImage = json.optBoolean(presenceKey, false)
        val uri = file?.takeIf { wantsImage }?.let { installFile(context, base, it) }
        if (uri == null) {
            clearFiles(context, base)
            BackgroundConfig.updateFocusCardBgUri(cardId, null)
        } else {
            BackgroundConfig.updateFocusCardBgUri(cardId, uri.toString())
        }
        BackgroundConfig.setFocusCardBackgroundEnabledState(
            json.optBoolean("isFocusCardBackgroundEnabled", BackgroundConfig.hasAnyFocusCardBg()),
        )
        val dim = json.focusDim()
        BackgroundConfig.setFocusCardBgDimValue(dim.single)
        BackgroundConfig.setFocusCardDualDimEnabledState(dim.dual)
        BackgroundConfig.setFocusCardBgDayDimValue(dim.day)
        BackgroundConfig.setFocusCardBgNightDimValue(dim.night)
        val opacity = json.focusOpacity()
        BackgroundConfig.setFocusCardBgOpacityValue(opacity.single)
        BackgroundConfig.setFocusCardDualOpacityEnabledState(opacity.dual)
        BackgroundConfig.setFocusCardBgDayOpacityValue(opacity.day)
        BackgroundConfig.setFocusCardBgNightOpacityValue(opacity.night)
    }

    override suspend fun reset(context: Context) {
        BackgroundManager.clearFocusCardBackground(context, cardId)
    }
}

internal object DashboardBackgroundAsset : ThemeAsset {
    override val base = "dashboard_card_bg"

    override fun currentFile(context: Context): File? = currentAssetFile(context, base)

    override fun writeConfig(json: JSONObject) {
        json.put("hasDashboardCardBg", BackgroundConfig.dashboardCardBgUri != null)
        json.put("isDashboardCardBackgroundEnabled", BackgroundConfig.isDashboardCardBackgroundEnabled)
        json.put("dashboardCardBgDim", BackgroundConfig.dashboardCardBgDim.toDouble())
        json.put("isDashboardCardDualDimEnabled", BackgroundConfig.isDashboardCardDualDimEnabled)
        json.put("dashboardCardBgDayDim", BackgroundConfig.dashboardCardBgDayDim.toDouble())
        json.put("dashboardCardBgNightDim", BackgroundConfig.dashboardCardBgNightDim.toDouble())
        json.put("dashboardCardBgOpacity", BackgroundConfig.dashboardCardBgOpacity.toDouble())
        json.put("isDashboardCardDualOpacityEnabled", BackgroundConfig.isDashboardCardDualOpacityEnabled)
        json.put("dashboardCardBgDayOpacity", BackgroundConfig.dashboardCardBgDayOpacity.toDouble())
        json.put("dashboardCardBgNightOpacity", BackgroundConfig.dashboardCardBgNightOpacity.toDouble())
    }

    override suspend fun apply(context: Context, json: JSONObject, file: File?) {
        val wantsImage = json.optBoolean("hasDashboardCardBg", false)
        val uri = file?.takeIf { wantsImage }?.let { installFile(context, base, it) }
        if (uri == null) {
            clearFiles(context, base)
            BackgroundConfig.updateDashboardCardBgUri(null)
        } else {
            BackgroundConfig.updateDashboardCardBgUri(uri.toString())
        }
        BackgroundConfig.setDashboardCardBackgroundEnabledState(
            json.optBoolean("isDashboardCardBackgroundEnabled", false),
        )
        val dim = json.dashboardDim()
        BackgroundConfig.setDashboardCardBgDimValue(dim.single)
        BackgroundConfig.setDashboardCardDualDimEnabledState(dim.dual)
        BackgroundConfig.setDashboardCardBgDayDimValue(dim.day)
        BackgroundConfig.setDashboardCardBgNightDimValue(dim.night)
        val opacity = json.dashboardOpacity()
        BackgroundConfig.setDashboardCardBgOpacityValue(opacity.single)
        BackgroundConfig.setDashboardCardDualOpacityEnabledState(opacity.dual)
        BackgroundConfig.setDashboardCardBgDayOpacityValue(opacity.day)
        BackgroundConfig.setDashboardCardBgNightOpacityValue(opacity.night)
    }

    override suspend fun reset(context: Context) {
        BackgroundManager.clearDashboardCardBackground(context)
    }
}

internal object FontAsset : ThemeAsset {
    override val base = "font"

    override fun currentFile(context: Context): File? =
        FontConfig.customFontFilename?.let { File(context.filesDir, it).takeIf(File::isFile) }

    override fun writeConfig(json: JSONObject) {
        json.put("isFontEnabled", FontConfig.isCustomFontEnabled)
        json.put("fontMode", FontConfig.fontMode.serializedName)
    }

    override suspend fun apply(context: Context, json: JSONObject, file: File?) {
        when (themeFontMode(json, file)) {
            FontMode.SYSTEM_DEFAULT -> FontConfig.setFontMode(context, FontMode.SYSTEM_DEFAULT)
            FontMode.APP_DEFAULT -> FontConfig.setFontMode(context, FontMode.APP_DEFAULT)
            FontMode.CUSTOM -> FontConfig.applyCustomFont(context, checkNotNull(file))
        }
    }

    override suspend fun reset(context: Context) {
        FontConfig.clearFont(context)
    }
}

internal fun themeFontMode(json: JSONObject, file: File?): FontMode {
    val mode = FontMode.fromSerializedName(json.optString("fontMode"))
        ?: if (json.optBoolean("isFontEnabled")) FontMode.CUSTOM else FontMode.APP_DEFAULT
    return if (mode == FontMode.CUSTOM && file == null) FontMode.APP_DEFAULT else mode
}

internal fun themeHomeLayout(json: JSONObject): String? = when (val layout = json.optString("homeLayoutStyle")) {
    "default", "sign" -> "circle"
    "kernelsu", "circle", "focus", "dashboard_ui", "stats" -> layout
    else -> null
}

internal object HomeLayoutAsset : ThemeAsset {
    override val base = "home_layout"

    override fun currentFile(context: Context): File? = null

    override fun writeConfig(json: JSONObject) {
        json.put(
            "homeLayoutStyle",
            APApplication.sharedPreferences.getString(
                "home_layout_style",
                APApplication.HOME_LAYOUT_STYLE_DEFAULT,
            ),
        )
    }

    override suspend fun apply(context: Context, json: JSONObject, file: File?) {
        val layout = themeHomeLayout(json) ?: return
        APApplication.sharedPreferences.edit().putString("home_layout_style", layout).apply()
    }

    override suspend fun reset(context: Context) {
        APApplication.sharedPreferences.edit()
            .putString("home_layout_style", APApplication.HOME_LAYOUT_STYLE_DEFAULT)
            .apply()
    }
}
