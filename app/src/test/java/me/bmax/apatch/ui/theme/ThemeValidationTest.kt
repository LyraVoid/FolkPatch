package me.bmax.apatch.ui.theme

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeValidationTest {
    @Test
    fun missingFieldsGainDefaultsAndInvalidEnumFallsBack() {
        val json = JSONObject()
            .put("customColor", "not-a-color")
            .put("backgroundOpacity", 4.0)
            .put("nightModeEnabled", "false")

        val warnings = ThemeValidation.validate(json, emptyMap())

        assertFalse(json.has("customColor"))
        assertTrue(json.getDouble("backgroundOpacity") <= 1.0)
        assertFalse(json.getBoolean("nightModeEnabled"))
        assertTrue(json.has("homeLayoutStyle"))
        assertTrue(json.has("isListWorkingCardModeHidden"))
        assertTrue(warnings.isNotEmpty())
    }

    @Test
    fun invalidLanguageIsRetainedAsCurrentPreference() {
        val json = JSONObject().put("appLanguage", "definitely not a language tag")

        val warnings = ThemeValidation.validate(json, emptyMap())

        assertFalse(json.has("appLanguage"))
        assertTrue(warnings.any { it.contains("appLanguage") })
    }
}
