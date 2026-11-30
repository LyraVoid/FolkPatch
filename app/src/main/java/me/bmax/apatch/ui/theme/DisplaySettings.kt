package me.bmax.apatch.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import me.bmax.apatch.APApplication

internal object DisplaySettings {
    val scaleRange = 0.8f..1.1f
    val descriptionLinesRange = 1..5

    var pageScale by mutableFloatStateOf(1f)
        private set
    var moduleDescriptionLines by mutableIntStateOf(4)
        private set

    fun load(context: Context) {
        val prefs = APApplication.sharedPreferences
        pageScale = if (prefs.contains("page_scale")) {
            prefs.getFloat("page_scale", 1f).coerceIn(scaleRange)
        } else {
            val oldDpi = context.getSharedPreferences("settings", Context.MODE_PRIVATE).getInt("app_dpi", -1)
            legacyScale(oldDpi, context.resources.displayMetrics.densityDpi).also { scale ->
                prefs.edit { putFloat("page_scale", scale) }
            }
        }
        moduleDescriptionLines = prefs.getInt("module_description_max_lines", 4).coerceIn(descriptionLinesRange)
    }

    fun savePageScale(value: Float) {
        pageScale = value.coerceIn(scaleRange)
        APApplication.sharedPreferences.edit { putFloat("page_scale", pageScale) }
    }

    fun saveModuleDescriptionLines(value: Int) {
        moduleDescriptionLines = value.coerceIn(descriptionLinesRange)
        APApplication.sharedPreferences.edit { putInt("module_description_max_lines", moduleDescriptionLines) }
    }

    internal fun legacyScale(oldDpi: Int, systemDpi: Int): Float =
        if (oldDpi <= 0 || systemDpi <= 0) 1f else (oldDpi.toFloat() / systemDpi).coerceIn(scaleRange)
}
