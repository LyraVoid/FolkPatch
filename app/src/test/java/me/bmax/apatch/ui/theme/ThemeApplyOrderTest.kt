package me.bmax.apatch.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeApplyOrderTest {
    @Test
    fun originalAndAppliedBracketResourcesSettingsAndPrecedeLanguage() {
        val phases = themeApplyPhases(ThemeSelection.All)

        assertEquals(ThemeApplyPhase.ORIGINAL, phases.first())
        assertTrue(
            phases.indexOf(ThemeApplyPhase.ORIGINAL) <
                phases.indexOf(ThemeApplyPhase.RESOURCES),
        )
        assertTrue(
            phases.indexOf(ThemeApplyPhase.SETTINGS) <
                phases.indexOf(ThemeApplyPhase.APPLIED),
        )
        assertTrue(
            phases.indexOf(ThemeApplyPhase.APPLIED) <
                phases.indexOf(ThemeApplyPhase.LANGUAGE),
        )
        assertEquals(ThemeApplyPhase.LANGUAGE, phases.last())
    }

    @Test
    fun languageIsAbsentWhenThatPartIsNotSelected() {
        val phases = themeApplyPhases(ThemeSelection(setOf(ThemePart.COLORS)))

        assertTrue(ThemeApplyPhase.LANGUAGE !in phases)
        assertEquals(ThemeApplyPhase.APPLIED, phases.last())
    }
}
