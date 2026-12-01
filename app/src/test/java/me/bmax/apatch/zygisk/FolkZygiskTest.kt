package me.bmax.apatch.zygisk

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class FolkZygiskTest {
    private fun payload() = JSONObject(
        """{
        "schema_version":1,"enabled":false,"engine_available":true,
        "enable_blockers":[],"external_providers":[],
        "injection_state":"unverified","reboot_required":null,
        "startup_failures":0,"startup_blocked":false,
        "startup_failure_code":null,"startup_failure_detail":null,
        "startup_generation":7,
        "runtime":null,
        "engine":{"installed_version":"abc","matches_embedded_assets":true,"can_install":true},
        "modules":[]
    }""",
    )

    @Test
    fun unknownRebootStateIsNotFalse() {
        val status = FolkZygiskStatus.fromJson(payload())
        assertNull(status.rebootRequired)
        assertEquals(7L, status.startupGeneration)
        assertEquals("abc", status.engineVersion)
        assertEquals(true, status.matchesAssets)
        assertTrue(status.canInstall)
    }

    @Test
    fun malformedFieldsFailInsteadOfDefaulting() {
        for ((key, value) in listOf(
            "schema_version" to 2,
            "enabled" to "false",
            "startup_failures" to -1,
            "injection_state" to "unknown",
            "reboot_required" to "false",
            "startup_failure_code" to "made_up",
        )) {
            assertThrows(Exception::class.java) {
                FolkZygiskStatus.fromJson(payload().put(key, value))
            }
        }
        for (key in listOf("enable_blockers", "external_providers", "injection_state")) {
            val missing = payload().apply { remove(key) }
            assertThrows(Exception::class.java) { FolkZygiskStatus.fromJson(missing) }
        }
    }

    @Test
    fun clearedDiagnosticsAreNullInsteadOfText() {
        val status = FolkZygiskStatus.fromJson(payload())
        assertEquals(null, status.startupFailureCode)
        assertEquals(null, status.startupFailureDetail)
        assertEquals(null, status.runtime)
    }

    @Test
    fun implementationAvailabilityRequiresTheEngineOrAnExternalProvider() {
        assertFalse(FolkZygiskStatus.fromJson(payload()).providesImplementation())
        assertTrue(
            FolkZygiskStatus.fromJson(payload().put("enabled", true)).providesImplementation(),
        )
        assertTrue(
            FolkZygiskStatus.fromJson(
                payload().put("external_providers", org.json.JSONArray().put("rezygisk")),
            ).providesImplementation(),
        )
        assertFalse(
            FolkZygiskStatus.fromJson(
                payload().put("enabled", true).put("engine_available", false)
                    .put("injection_state", "failed"),
            ).providesImplementation(),
        )
    }

    @Test
    fun runtimeIsValidatedPerAbi() {
        val status = FolkZygiskStatus.fromJson(
            payload().put(
                "runtime",
                JSONObject(
                    """{"schema_version":1,"boot_id":"b","monitor_pid":1,
                    "monitor_start_ticks":1,"ready":true,"tracing_state":0,"reason":"",
                    "abis":{
                      "64":{"supported":true,"daemon_running":true,"daemon_pid":2,
                        "daemon_start_ticks":2,"zygote_pid":3,"zygote_start_ticks":3,
                        "injected":true,"reason":""},
                      "32":{"supported":false,"daemon_running":false,"daemon_pid":-1,
                        "daemon_start_ticks":0,"zygote_pid":0,"zygote_start_ticks":0,
                        "injected":false,"reason":""}
                    }}""",
                ),
            ).put("injection_state", "injected"),
        )
        val abis = requireNotNull(status.runtime).abis
        assertTrue(abis.getValue("64").injected)
        assertFalse(abis.getValue("32").supported)
    }
}
