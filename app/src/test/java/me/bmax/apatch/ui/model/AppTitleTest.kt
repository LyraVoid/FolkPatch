package me.bmax.apatch.ui.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AppTitleTest {
    @Test
    fun supportedKeysKeepTheirSelection() {
        assertEquals(listOf("apatch", "folkpatch", "fpatch", "custom"), AppTitle.entries.map { it.key })
        AppTitle.entries.forEach { assertEquals(it, AppTitle.fromKey(it.key)) }
    }

    @Test
    fun oldKeysResolveToAnAvailableSelection() {
        assertEquals(AppTitle.FPATCH, AppTitle.fromKey("folksu"))
        for (key in listOf(null, "apatchx", "kernelsu", "unknown")) {
            assertEquals(AppTitle.FOLKPATCH, AppTitle.fromKey(key))
        }
    }
}
