package me.bmax.apatch.ui.model

import androidx.annotation.StringRes
import me.bmax.apatch.R

internal enum class AppTitle(val key: String, @StringRes val label: Int) {
    APATCH("apatch", R.string.app_title_apatch),
    FOLKPATCH("folkpatch", R.string.app_title_folkpatch),
    FPATCH("fpatch", R.string.app_title_fpatch),
    CUSTOM("custom", R.string.app_title_custom);

    companion object {
        fun fromKey(key: String?): AppTitle = when (key) {
            "folksu" -> FPATCH
            else -> entries.firstOrNull { it.key == key } ?: FOLKPATCH
        }
    }
}
