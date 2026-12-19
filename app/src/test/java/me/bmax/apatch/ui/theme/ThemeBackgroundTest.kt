package me.bmax.apatch.ui.theme

import java.io.File
import java.nio.file.Files
import me.bmax.apatch.ui.navigation.Route
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeBackgroundTest {
    @Test fun failedWriteKeepsOldImageAndSuccessfulSwitchRemovesOtherFormats() {
        val dir = Files.createTempDirectory("theme-image").toFile()
        try {
            val target = File(dir, "background_home.jpg").apply { writeText("A") }
            assertTrue(runCatching {
                replaceBackgroundFile(target) { it.writeText("partial"); error("interrupted") }
            }.isFailure)
            assertTrue(runCatching { replaceBackgroundFile(target) {} }.isFailure)
            assertEquals("A", target.readText())
            assertEquals(listOf(target), dir.listFiles()!!.toList())
            for (value in listOf("B", "A")) {
                replaceBackgroundFile(target) { it.writeText(value) }
                assertEquals(value, target.readText())
            }
            val other = File(dir, "background_home.webp")
            replaceBackgroundFile(other) { it.writeText("new") }
            assertEquals(listOf(other), dir.listFiles()!!.toList())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test fun onlyPagesWithWallpaperUseWallpaperMaterials() {
        val wallpaper = WallpaperAppearance(true, "main", true, mapOf(Route.Home to "home"),
            null, 0f, 1f, 0f, DayNightValue(0f, false, 0f, 0f))
        assertEquals("home", wallpaper.activeUri(Route.Home))
        assertNull(wallpaper.activeUri(Route.Settings))
        assertEquals("main", wallpaper.copy(multi = false).activeUri(Route.Settings))
        assertEquals("video", wallpaper.copy(videoUri = "video").activeUri(Route.Settings))
        assertNull(wallpaper.copy(enabled = false, videoUri = "video").activeUri(Route.Home))
    }

    @Test fun missingWallpaperWarnsOnlyWhenNoMatchingPageExists() {
        val json = JSONObject().put("isBackgroundEnabled", true).put("isMultiBackgroundEnabled", true)
        val files = mapOf("background_home.png" to File("background_home.png"))
        assertFalse(ThemeValidation.validate(json, files).any { it.contains("Wallpaper") })
        json.put("isMultiBackgroundEnabled", false)
        assertTrue(ThemeValidation.validate(json, files).any { it.contains("Wallpaper") })
    }
}
