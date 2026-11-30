package me.bmax.apatch.ui.theme

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object ThemeLanguage {
    fun currentTags(): String = AppCompatDelegate.getApplicationLocales().toLanguageTags()

    fun setTags(tags: String) {
        AppCompatDelegate.setApplicationLocales(
            if (tags.isEmpty()) LocaleListCompat.getEmptyLocaleList()
            else LocaleListCompat.forLanguageTags(tags),
        )
    }
}
