package me.bmax.apatch.data.security

import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class SecurityRepositoryTest {
    private class Prefs {
        val values = mutableMapOf<String, String>()
        var canCommit = true
        val prefs: SharedPreferences = Proxy.newProxyInstance(
            SharedPreferences::class.java.classLoader, arrayOf(SharedPreferences::class.java),
        ) { _, method, args ->
            when (method.name) {
                "getString" -> values[args!![0]] ?: args[1]
                "contains" -> values.containsKey(args!![0])
                "edit" -> editor()
                else -> error("Unexpected prefs call: ${method.name}")
            }
        } as SharedPreferences

        private fun editor(): SharedPreferences.Editor {
            val changes = mutableMapOf<String, String?>()
            fun apply() {
                changes.forEach { (key, value) ->
                    if (value == null) values.remove(key) else values[key] = value
                }
            }
            lateinit var editor: SharedPreferences.Editor
            editor = Proxy.newProxyInstance(
                SharedPreferences.Editor::class.java.classLoader, arrayOf(SharedPreferences.Editor::class.java),
            ) { _, method, args ->
                when (method.name) {
                    "putString" -> { changes[args!![0] as String] = args[1] as String?; editor }
                    "remove" -> { changes[args!![0] as String] = null; editor }
                    "commit" -> { if (canCommit) apply(); canCommit }
                    "apply" -> { apply(); Unit }
                    else -> error("Unexpected editor call: ${method.name}")
                }
            } as SharedPreferences.Editor
            return editor
        }
    }

    private fun repository(prefs: Prefs, canAuthenticate: () -> Boolean = { true }) =
        SecurityRepositoryImpl(prefs.prefs, Dispatchers.Unconfined, canAuthenticate)

    @Test fun freshInstallationIsOff() = runBlocking {
        val repo = repository(Prefs())
        assertFalse(repo.state.value.loaded)
        repo.initialize()
        val state = repo.state.value
        assertTrue(state.loaded)
        assertFalse(state.storageError)
        assertFalse(state.config.enabled)
        SecurityTarget.entries.forEach { assertFalse(state.config.isProtected(it)) }
    }

    @Test fun switchAndTargetsSurviveReloading() = runBlocking {
        val prefs = Prefs()
        val repo = repository(prefs)
        val targets = setOf(SecurityTarget.MODULE_INSTALL, SecurityTarget.REBOOT)
        assertTrue(repo.updateConfig(SecurityConfig.create(enabled = true, protectedTargets = targets)))
        val restored = repository(prefs)
        restored.initialize()
        assertFalse(restored.state.value.storageError)
        assertTrue(restored.state.value.config.enabled)
        assertEquals(targets, restored.state.value.config.protectedTargets)
    }

    @Test fun legacyBiometricPolicyTurnsTheSwitchOn() = runBlocking {
        val prefs = Prefs()
        prefs.values["config"] =
            "{\"version\":2,\"default\":\"biometric\",\"fallback\":false,\"targets\":{\"module_install\":\"none\"}}"
        val repo = repository(prefs)
        repo.initialize()
        assertFalse(repo.state.value.storageError)
        assertTrue(repo.state.value.config.enabled)
        assertFalse(repo.state.value.config.isProtected(SecurityTarget.MODULE_INSTALL))
        assertTrue(repo.state.value.config.isProtected(SecurityTarget.REBOOT))
        assertTrue(prefs.values.getValue("config").contains("\"version\":5"))
    }

    @Test fun legacyCredentialPoliciesStayProtectedAfterMigration() = runBlocking {
        val prefs = Prefs()
        prefs.values["config"] =
            "{\"version\":3,\"default\":\"pin\",\"fallback\":true,\"targets\":{\"module_flash\":\"none\"}}"
        prefs.values["pin_record"] = "retired"
        val repo = repository(prefs)
        repo.initialize()
        assertFalse(repo.state.value.storageError)
        assertTrue(repo.state.value.config.enabled)
        assertTrue(repo.state.value.config.isProtected(SecurityTarget.MODULE_INSTALL))
        assertFalse(repo.state.value.config.isProtected(SecurityTarget.MODULE_FLASH))
        assertFalse(prefs.values.containsKey("pin_record"))
    }

    @Test fun legacyModuleManagementPolicyMigratesToBothTriggers() = runBlocking {
        for (version in 1..2) {
            for (method in listOf("none", "biometric")) {
                val prefs = Prefs()
                prefs.values["config"] = "{\"version\":$version,\"default\":\"biometric\",\"fallback\":false," +
                    "\"targets\":{\"module_manage\":\"$method\",\"settings\":\"biometric\"}}"
                val repo = repository(prefs)
                repo.initialize()
                assertFalse(repo.state.value.storageError)
                val expected = method != "none"
                assertTrue(repo.state.value.config.isProtected(SecurityTarget.MODULE_UNINSTALL) == expected)
                assertTrue(repo.state.value.config.isProtected(SecurityTarget.MODULE_DISABLE) == expected)
                assertFalse(prefs.values.getValue("config").contains("module_manage"))
                assertFalse(prefs.values.getValue("config").contains("settings"))
            }
        }
    }

    @Test fun retiredTargetsAreDroppedOnUpgrade() = runBlocking {
        val prefs = Prefs()
        prefs.values["config"] = "{\"version\":4,\"targets\":[\"app_start\",\"theme_import\",\"module_install\"]}"
        val repo = repository(prefs)
        repo.initialize()
        assertFalse(repo.state.value.storageError)
        assertTrue(repo.state.value.config.enabled)
        assertEquals(setOf(SecurityTarget.MODULE_INSTALL), repo.state.value.config.protectedTargets)
        assertFalse(prefs.values.getValue("config").contains("app_start"))
        assertFalse(prefs.values.getValue("config").contains("theme_import"))
    }

    @Test fun versionThreeDropsRetiredOverridesAndKeepsFlashProtection() = runBlocking {
        val prefs = Prefs()
        prefs.values["config"] = """{"version":3,"default":"none","fallback":false,"targets":{"app_start":"biometric","theme_import":"none","module_flash":"biometric"}}"""

        val repo = repository(prefs)
        repo.initialize()

        assertFalse(repo.state.value.storageError)
        assertTrue(repo.state.value.config.enabled)
        assertEquals(setOf(SecurityTarget.MODULE_FLASH), repo.state.value.config.protectedTargets)
        val restored = repository(prefs)
        restored.initialize()
        assertFalse(restored.state.value.storageError)
        assertEquals(repo.state.value.config, restored.state.value.config)
    }

    @Test fun emptyUpgradeLeavesTheSwitchOff() = runBlocking {
        val prefs = Prefs()
        prefs.values["config"] = "{\"version\":4,\"targets\":[\"app_start\"]}"
        val repo = repository(prefs)
        repo.initialize()
        assertFalse(repo.state.value.storageError)
        assertFalse(repo.state.value.config.enabled)
        assertTrue(repo.state.value.config.protectedTargets.isEmpty())
    }

    @Test fun malformedPoliciesFailClosedWithoutBeingOverwritten() = runBlocking {
        listOf(
            "{\"version\":\"2\",\"default\":\"none\",\"targets\":{}}",
            "{\"version\":2,\"default\":\"unknown\",\"targets\":{}}",
            "{\"version\":2,\"default\":\"password\",\"targets\":{}}",
            "{\"version\":2,\"targets\":{}}",
            "{\"version\":2,\"default\":\"none\",\"targets\":[]}",
            "{\"version\":2,\"default\":\"none\",\"targets\":{\"unknown\":\"none\"}}",
            "{\"version\":2,\"default\":\"none\",\"targets\":{\"module_install\":\"unknown\"}}",
            "{\"version\":4,\"targets\":{}}",
            "{\"version\":4,\"targets\":[\"unknown\"]}",
            "{\"version\":5,\"targets\":[\"module_install\"]}",
            "{\"version\":5,\"enabled\":true}",
            "{\"version\":5,\"enabled\":true,\"targets\":[\"unknown\"]}",
        ).forEach { raw ->
            val prefs = Prefs().also { it.values["config"] = raw }
            val repo = repository(prefs)
            repo.initialize()
            assertTrue(raw, repo.state.value.storageError)
            assertFalse(repo.updateConfig(SecurityConfig.create()))
            assertTrue(raw, prefs.values["config"] == raw)
        }
    }

    @Test fun failedWritesNeverLookUnprotected() = runBlocking {
        val prefs = Prefs()
        val repo = repository(prefs)
        repo.initialize()
        prefs.canCommit = false
        assertFalse(repo.updateConfig(SecurityConfig.create(enabled = true, protectedTargets = setOf(SecurityTarget.REBOOT))))
        assertTrue(repo.state.value.storageError)
        assertFalse(repo.state.value.config.isProtected(SecurityTarget.REBOOT))

        val legacy = Prefs()
        legacy.values["config"] =
            "{\"version\":2,\"default\":\"biometric\",\"fallback\":false,\"targets\":{}}"
        legacy.canCommit = false
        val migrating = repository(legacy)
        migrating.initialize()
        assertTrue(migrating.state.value.storageError)
        assertTrue(legacy.values["config"]!!.contains("\"version\":2"))
    }

    @Test fun deviceWithoutAnyPromptDegradesToOff() = runBlocking {
        val prefs = Prefs()
        prefs.values["config"] = "{\"version\":5,\"enabled\":true,\"targets\":[\"module_install\",\"reboot\"]}"
        val repo = repository(prefs, canAuthenticate = { false })
        repo.initialize()
        assertFalse(repo.state.value.storageError)
        assertFalse(repo.state.value.config.enabled)
        val restored = repository(prefs)
        restored.initialize()
        assertFalse(restored.state.value.config.enabled)
    }

    @Test fun retiredCredentialRecordsAreDropped() = runBlocking {
        val prefs = Prefs()
        prefs.values["config"] = "{\"version\":5,\"enabled\":true,\"targets\":[\"module_install\"]}"
        prefs.values["pin_record"] = "retired"
        prefs.values["pattern_record"] = "retired"
        prefs.values["password_record"] = "retired"
        val repo = repository(prefs)
        repo.initialize()
        assertFalse(repo.state.value.storageError)
        assertTrue(repo.state.value.config.isProtected(SecurityTarget.MODULE_INSTALL))
        assertFalse(prefs.values.containsKey("pin_record"))
        assertFalse(prefs.values.containsKey("pattern_record"))
        assertFalse(prefs.values.containsKey("password_record"))
    }
}
