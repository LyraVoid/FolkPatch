package me.bmax.apatch.ui.screen.settings

import me.bmax.apatch.APApplication.State
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchTest {
    @Test
    fun functionSearchRequiresReadyPatchAndVerifiedRoot() {
        val ready = SettingsAvailability(State.KERNELPATCH_INSTALLED, State.ANDROIDPATCH_NEED_UPDATE, true)
        val setting = SettingEntry("function_shizuku", 0, category = SettingCategory.FUNCTION)
        assertTrue(isSearchableSetting(setting, ready))
        assertFalse(isSearchableSetting(setting, ready.copy(rootReady = null)))
        assertFalse(isSearchableSetting(setting, ready.copy(rootReady = false)))
        assertFalse(isSearchableSetting(setting, ready.copy(android = State.ANDROIDPATCH_INSTALLING)))
        assertFalse(isSearchableSetting(setting, ready.copy(kernel = State.UNKNOWN_STATE)))
        assertFalse(isSearchableSetting(setting.copy(key = "function_jailbreak"), ready))
    }

    @Test
    fun backupAndAuthenticationSearchRespectParentOptions() {
        val ready = SettingsAvailability(State.KERNELPATCH_INSTALLED, State.ANDROIDPATCH_INSTALLED, true)
        val webDav = SettingEntry("backup_webdav", 0, category = SettingCategory.BACKUP)
        val strong = SettingEntry("security_strong_biometric", 0, category = SettingCategory.SECURITY)
        assertFalse(isSearchableSetting(webDav, ready))
        assertTrue(isSearchableSetting(webDav, ready, cloudBackup = true))
        assertFalse(isSearchableSetting(strong, ready, canAuthenticate = true))
        assertTrue(isSearchableSetting(strong, ready, canAuthenticate = true, biometricLogin = true))
    }

    @Test
    fun themeStoreSearchTargetsItsOwnRow() {
        val storeMode = SettingsRegistry.allSettings.single { it.key == "appearance_theme_store_mode" }
        assertEquals(me.bmax.apatch.R.string.settings_theme_mode, storeMode.titleResId)
        assertFalse(SettingsRegistry.allSettings.any { it.key == "appearance_theme_mode" })
    }
    private fun entry(
        key: String,
        title: String,
        summary: String = "",
        category: SettingCategory = SettingCategory.GENERAL,
        categoryName: String = "General",
    ) = ResolvedEntry(
        entry = SettingEntry(key, titleResId = 0, category = category),
        title = title,
        summary = summary,
        categoryName = categoryName,
    )

    @Test
    fun everyTokenMustMatch() {
        val entries = listOf(
            entry("theme", "Theme color", "Change the accent"),
            entry("update", "Check update", "Download the latest release"),
        )

        assertEquals(
            listOf("theme"),
            settingsSearchResults("accent theme", entries).map { it.entry.key },
        )
        assertTrue(settingsSearchResults("accent update", entries).isEmpty())
    }

    @Test
    fun categoryNameIsSearchable() {
        val entries = listOf(
            entry(
                key = "backup",
                title = "Local backup",
                category = SettingCategory.BACKUP,
                categoryName = "Backup",
            ),
        )

        assertEquals(entries, settingsSearchResults("backup", entries))
    }

    @Test
    fun matchRangesAreCaseInsensitiveAndMerged() {
        assertEquals(
            listOf(0..4),
            settingsMatchRanges("Theme", listOf("theme", "he")),
        )
    }

    @Test
    fun queryWhitespaceIsIgnored() {
        assertEquals(listOf("search", "theme"), settingsSearchTokens("  search   theme "))
    }

    @Test
    fun contrastSelectorIsNotIndexed() {
        assertTrue(SettingsRegistry.allSettings.none { it.key == "appearance_color_contrast" })
    }
}
