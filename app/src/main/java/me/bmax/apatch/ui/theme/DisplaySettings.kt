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
        // A legacy app_dpi used to rescale every dimension; carrying it over made this manager
        // render larger than the reference. The scale is reset once, then the slider owns it.
        if (!prefs.getBoolean("page_scale_normalized", false)) {
            prefs.edit {
                putFloat("page_scale", 1f)
                putBoolean("page_scale_normalized", true)
            }
        }
        pageScale = prefs.getFloat("page_scale", 1f).coerceIn(scaleRange)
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
}
