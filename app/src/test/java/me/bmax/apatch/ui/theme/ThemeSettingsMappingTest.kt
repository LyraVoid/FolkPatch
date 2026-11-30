package me.bmax.apatch.ui.theme

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeSettingsMappingTest {
    @Test
    fun exportAndImportAreSymmetric() {
        val original = FakeStore(
            customColor = "teal",
            exactColor = 0xFF123456.toInt(),
            dynamicColor = false,
            colorGenerationMode = "custom",
            colorStandard = "MD3_2021",
            colorStyle = "Vibrant",
            colorContrast = "HIGH",
            nightModeEnabled = false,
            nightModeFollowSys = false,
            statsTopLayout = "grid",
            listWorkingCardModeHidden = true,
            homeLayoutStyle = "focus",
            language = "zh-CN",
        )
        val json = JSONObject()

        ThemeSettingsMapping.write(json, original)

        assertEquals("teal", json.getString("customColor"))
        assertEquals(0xFF123456.toInt(), json.getInt(ThemeSettingsMapping.KEY_COLOR))
        assertEquals("MD3_2021", json.getString("colorStandard"))
        assertFalse(json.getBoolean("nightModeFollowSys"))
        assertEquals("zh-CN", json.getString("appLanguage"))

        val restored = FakeStore()
        ThemeSettingsMapping.apply(json, restored)
        ThemeSettingsMapping.applyLanguage(json, restored)

        assertEquals(original.customColor, restored.customColor)
        assertEquals(original.exactColor, restored.exactColor)
        assertEquals(original.dynamicColor, restored.dynamicColor)
        assertEquals(original.colorGenerationMode, restored.colorGenerationMode)
        assertEquals(original.colorStyle, restored.colorStyle)
        assertEquals(original.colorContrast, restored.colorContrast)
        assertEquals(original.nightModeEnabled, restored.nightModeEnabled)
        assertEquals(original.nightModeFollowSys, restored.nightModeFollowSys)
        assertEquals(original.statsTopLayout, restored.statsTopLayout)
        assertEquals(original.listWorkingCardModeHidden, restored.listWorkingCardModeHidden)
        assertEquals(original.homeLayoutStyle, restored.homeLayoutStyle)
        assertEquals(original.language, restored.language)
    }

    @Test
    fun resetRestoresDefaultsAndClearsExactSeed() {
        val store = FakeStore(
            exactColor = 42,
            dynamicColor = false,
            nightModeEnabled = false,
            statsTopLayout = "grid",
            listWorkingCardModeHidden = true,
        )

        ThemeSettingsMapping.reset(store)

        assertNull(store.exactColor)
        assertEquals("indigo", store.customColor)
        assertTrue(store.dynamicColor)
        assertTrue(store.nightModeEnabled)
        assertTrue(store.nightModeFollowSys)
        assertEquals("list", store.statsTopLayout)
        assertFalse(store.listWorkingCardModeHidden)
    }

    @Test
    fun legacyExactColorKeyIsAppliedAndExportUsesCurrentKey() {
        val store = FakeStore()
        ThemeSettingsMapping.applyColors(
            JSONObject()
                .put("customColor", "blue")
                .put(ThemeSettingsMapping.LEGACY_KEY_COLOR, 0xFFABCDEF.toInt()),
            store,
        )
        val json = JSONObject()
        ThemeSettingsMapping.writeColors(json, store)

        assertEquals(0xFFABCDEF.toInt(), store.exactColor)
        assertEquals(0xFFABCDEF.toInt(), json.getInt(ThemeSettingsMapping.KEY_COLOR))
        assertFalse(json.has(ThemeSettingsMapping.LEGACY_KEY_COLOR))
    }

    private data class FakeStore(
        override var customColor: String = "indigo",
        override var exactColor: Int? = null,
        override var dynamicColor: Boolean = true,
        override var colorGenerationMode: String = "custom",
        override var colorStandard: String = "M3E_2025",
        override var colorStyle: String = "TonalSpot",
        override var colorContrast: String = "STANDARD",
        override var nightModeEnabled: Boolean = true,
        override var nightModeFollowSys: Boolean = true,
        override var statsTopLayout: String = "list",
        override var listWorkingCardModeHidden: Boolean = false,
        override var homeLayoutStyle: String = "circle",
        override var language: String = "",
    ) : ThemeSettingsStore
}
