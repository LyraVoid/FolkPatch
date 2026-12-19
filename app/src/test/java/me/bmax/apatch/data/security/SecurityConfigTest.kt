package me.bmax.apatch.data.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityConfigTest {
    @Test
    fun absentTargetsAreNotProtected() {
        val config = SecurityConfig.create()
        assertFalse(config.enabled)
        SecurityTarget.entries.forEach { assertFalse(config.isProtected(it)) }
    }

    @Test
    fun theMasterSwitchGatesEveryTarget() {
        val config = SecurityConfig.create(
            enabled = false,
            protectedTargets = setOf(SecurityTarget.MODULE_INSTALL),
        )
        assertFalse(config.isProtected(SecurityTarget.MODULE_INSTALL))
        val enabled = config.withEnabled(true)
        assertTrue(enabled.isProtected(SecurityTarget.MODULE_INSTALL))
        assertFalse(enabled.isProtected(SecurityTarget.REBOOT))
        assertFalse(enabled.withEnabled(false).isProtected(SecurityTarget.MODULE_INSTALL))
    }

    @Test
    fun listedTargetsDoNotProtectUnlistedOnes() {
        val config = SecurityConfig.create(enabled = true, protectedTargets = setOf(SecurityTarget.REBOOT))
        assertTrue(config.isProtected(SecurityTarget.REBOOT))
        assertFalse(config.isProtected(SecurityTarget.MODULE_FLASH))
    }

    @Test
    fun targetsCanBeProtectedAndReleasedWithoutTouchingTheSwitch() {
        val config = SecurityConfig.create(enabled = true)
        val extended = config.withTarget(SecurityTarget.MODULE_DISABLE, true)
        assertTrue(extended.enabled)
        assertTrue(extended.isProtected(SecurityTarget.MODULE_DISABLE))
        val reduced = extended.withTarget(SecurityTarget.MODULE_DISABLE, false)
        assertTrue(reduced.enabled)
        assertFalse(reduced.isProtected(SecurityTarget.MODULE_DISABLE))
    }

    @Test
    fun configurationDefensivelyCopiesTargets() {
        val source = mutableSetOf(SecurityTarget.MODULE_INSTALL)
        val config = SecurityConfig.create(enabled = true, protectedTargets = source)
        source.clear()
        assertTrue(config.isProtected(SecurityTarget.MODULE_INSTALL))
    }

    @Test
    fun targetKeysAreStable() {
        assertEquals(SecurityTarget.entries.size, SecurityTarget.entries.map { it.key }.toSet().size)
        assertNull(SecurityTarget.fromKey("unknown"))
        assertNull(SecurityTarget.fromKey("app_start"))
        assertNull(SecurityTarget.fromKey("theme_import"))
        SecurityTarget.entries.forEach { assertEquals(it, SecurityTarget.fromKey(it.key)) }
    }
}
