package me.bmax.apatch.ui.screen.settings

import me.bmax.apatch.APApplication.State
import me.bmax.apatch.ui.theme.DisplaySettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchTest {
    @Test
    fun oldDpiMigratesToTheSupportedPageScale() {
        assertEquals(1f, DisplaySettings.legacyScale(-1, 420), 0f)
        assertEquals(0.9f, DisplaySettings.legacyScale(378, 420), 0.001f)
        assertEquals(0.8f, DisplaySettings.legacyScale(240, 420), 0f)
        assertEquals(1.1f, DisplaySettings.legacyScale(560, 420), 0f)
    }
    @Test
    fun relocatedSettingsAreIndexedUnderTheirNewPages() {
        val categories = SettingsRegistry.allSettings.associate { it.key to it.category }
        assertEquals(SettingCategory.APPEARANCE, categories["general_alt_icon"])
        assertEquals(SettingCategory.APPEARANCE, categories["general_dpi"])
        assertEquals(SettingCategory.APPEARANCE, categories["behavior_hide_fingerprint"])
        assertEquals(SettingCategory.BEHAVIOR, categories["appearance_nav_scheme"])
        assertEquals(SettingCategory.BEHAVIOR, categories["appearance_banner"])
        assertEquals(SettingCategory.BEHAVIOR, categories["module_more_info"])
        assertEquals(SettingCategory.AUTHENTICATION, categories["security_biometric_login"])
        assertEquals(SettingCategory.SECURITY, categories["security_clear_superkey"])
        assertEquals(SettingCategory.HUB, categories["general_send_log"])
        assertEquals("theme", SettingsRegistry.appearanceSection("appearance_switch_icon"))
        assertEquals("theme", SettingsRegistry.appearanceSection("appearance_discrete_slider"))
        for (key in listOf("appearance_save_theme", "appearance_import_theme", "appearance_reset_theme")) {
            assertEquals("wallpaper", SettingsRegistry.appearanceSection(key))
        }
        assertEquals("wallpaper", SettingsRegistry.appearanceSection("appearance_custom_background"))
        assertEquals("font", SettingsRegistry.appearanceSection("appearance_font_mode_custom"))
        assertEquals(null, SettingsRegistry.appearanceSection("appearance_home_layout"))
    }

    @Test
    fun relocatedSettingsRespectTheirParentChoices() {
        val entries = SettingsRegistry.allSettings.associateBy { it.key }
        val ready = SettingsAvailability(State.KERNELPATCH_INSTALLED, State.ANDROIDPATCH_INSTALLED, true)
        val noPatch = SettingsAvailability(State.UNKNOWN_STATE, State.UNKNOWN_STATE, null)
        val module = entries.getValue("module_more_info")
        val glass = entries.getValue("appearance_navbar_glass_blur")
        assertFalse(isSearchableSetting(module, noPatch))
        assertTrue(isSearchableSetting(module, ready))
        assertFalse(isSearchableSetting(glass, ready, floatingNavigation = false, navigationGlass = true))
        assertTrue(isSearchableSetting(glass, ready, navigationGlass = true))
    }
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
        assertEquals(me.bmax.apatch.R.string.settings_theme_store_mode_title, storeMode.titleResId)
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
