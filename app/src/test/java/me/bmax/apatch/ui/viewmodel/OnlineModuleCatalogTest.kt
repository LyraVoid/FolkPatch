package me.bmax.apatch.ui.viewmodel

import me.bmax.apatch.ui.viewmodel.OnlineModuleViewModel.OnlineModule
import org.junit.Assert.assertEquals
import org.junit.Test

class OnlineModuleCatalogTest {
    @Test
    fun sameNameKeepsDistinctVersionsAndDownloads() {
        val module = OnlineModule("AlwaysStrong", "1", "https://example.com/module.zip", "First")
        val otherVersion = module.copy(version = "2")
        val otherDownload = module.copy(url = "https://example.com/other.zip")
        val duplicate = module.copy(description = "Duplicate listing")

        assertEquals(
            listOf(module, otherVersion, otherDownload),
            uniqueCatalogModules(listOf(module, otherVersion, duplicate, otherDownload)),
        )
    }
}
