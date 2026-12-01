package me.bmax.apatch.sui

import me.bmax.apatch.ui.viewmodel.searchSuiApps
import me.bmax.apatch.ui.viewmodel.visibleSuiApps
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SuiTest {
    private fun statusPayload() = JSONObject(
        """{
            "schema_version":1,"state":"enabled_pending_reboot","reason":"","detail":"",
            "expectation":true,"installed":true,"payload_version":"13.5.4.3",
            "payload_current":true,"module_disabled":false,"reboot_required":true,
            "conflicts":[],"zygisk_enabled":true,"engine_available":true,
            "injection_state":"unverified","external_providers":[],
            "root_pids":[1],"shell_pids":[2],"daemon_healthy":true
        }""",
    )

    private val apps = listOf(
        SuiApp(10001, "com.example.alpha", "Alpha", SuiApp.MODE_ROOT),
        SuiApp(10002, "com.example.beta", "Beta", SuiApp.MODE_DEFAULT, requestsShizuku = true),
        SuiApp(10003, "com.example.gamma", "Gamma", SuiApp.MODE_DENY),
    )

    @Test
    fun modesMapFromStoredFlagsAndUnknownWordsStayUnconfigured() {
        assertEquals(SuiMode.DEFAULT, SuiMode.of(SuiApp.MODE_DEFAULT))
        assertEquals(SuiMode.ROOT, SuiMode.of(SuiApp.MODE_ROOT))
        assertEquals(SuiMode.SHELL, SuiMode.of(SuiApp.MODE_SHELL))
        assertEquals(SuiMode.DENY, SuiMode.of(SuiApp.MODE_DENY))
        assertEquals(SuiMode.HIDDEN, SuiMode.of(SuiApp.MODE_HIDE))
        assertEquals(SuiMode.DEFAULT, SuiMode.of(SuiApp.MODE_ROOT or SuiApp.MODE_SHELL))
    }

    @Test
    fun adbRootModeReadsTheTwoBits() {
        assertEquals(SuiAdbRootMode.OFF, SuiAdbRootMode.of(0))
        assertEquals(SuiAdbRootMode.ONCE, SuiAdbRootMode.of(SuiBridge.FLAG_ADB_ROOT_ONCE))
        assertEquals(SuiAdbRootMode.ALWAYS, SuiAdbRootMode.of(SuiBridge.FLAG_ADB_ROOT_ALWAYS))
    }

    @Test
    fun permissionDecisionsUseSuiVocabulary() {
        val root = SuiPermissionDecision.ALLOW_ROOT
        assertTrue(root.allowed)
        assertFalse(root.shell)
        assertFalse(root.onetime)

        val shell = SuiPermissionDecision.ALLOW_SHELL
        assertTrue(shell.allowed)
        assertTrue(shell.shell)
        assertFalse(shell.onetime)

        val once = SuiPermissionDecision.ALLOW_ONCE
        assertTrue(once.allowed)
        assertFalse(once.shell)
        assertTrue(once.onetime)

        val deny = SuiPermissionDecision.DENY
        assertFalse(deny.allowed)
        assertFalse(deny.onetime)

        val dismissed = SuiPermissionDecision.DISMISS
        assertFalse(dismissed.allowed)
        assertTrue(dismissed.onetime)
    }

    @Test
    fun shizukuFilterKeepsTheAppsSuiItselfLists() {
        assertEquals(listOf(10001, 10002), visibleSuiApps(apps, onlyShizukuApps = true).map { it.uid })
        assertEquals(listOf(10001, 10002, 10003), visibleSuiApps(apps, onlyShizukuApps = false).map { it.uid })
    }

    @Test
    fun searchMatchesLabelAndPackageIgnoringCase() {
        assertEquals(listOf(10001), searchSuiApps(apps, "alph").map { it.uid })
        assertEquals(listOf(10003), searchSuiApps(apps, "EXAMPLE.GAMMA").map { it.uid })
        assertEquals(3, searchSuiApps(apps, "  ").size)
        assertTrue(searchSuiApps(apps, "nothing-matches").isEmpty())
    }

    @Test
    fun pendingRebootIsSelectedButNotVerified() {
        val status = SuiStatus.fromJson(statusPayload())
        assertTrue(status.selected)
        assertFalse(status.verified)
        assertTrue(status.rebootRequired)
        assertFalse(status.needsDiagnostics)
    }

    @Test
    fun externalProviderIsNeverReportedAsVerified() {
        val json = statusPayload()
            .put("state", "enabled_external_unverified")
            .put("external_providers", JSONArray(listOf("zygisknext")))
        val status = SuiStatus.fromJson(json)
        assertTrue(status.selected)
        assertFalse(status.verified)
        assertTrue(status.needsDiagnostics)
        assertEquals(listOf("zygisknext"), status.externalProviders)
    }

    @Test
    fun malformedStatusFieldsFailInsteadOfDefaulting() {
        for ((key, value) in listOf(
            "schema_version" to 2,
            "state" to "running",
            "installed" to "true",
            "conflicts" to "none",
            "zygisk_enabled" to 1,
        )) {
            assertThrows(Exception::class.java) {
                SuiStatus.fromJson(statusPayload().put(key, value))
            }
        }
        val missing = statusPayload().apply { remove("daemon_healthy") }
        assertThrows(Exception::class.java) { SuiStatus.fromJson(missing) }
    }
}
