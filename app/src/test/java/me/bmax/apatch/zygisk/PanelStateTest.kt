package me.bmax.apatch.zygisk

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PanelStateTest {
    private fun status(
        enabled: Boolean = true,
        engine: Boolean = true,
        external: List<String> = emptyList(),
        state: String = "unverified",
        blocked: Boolean = false,
        failures: Int = 0,
        code: String? = null,
        matches: Boolean? = true,
        canInstall: Boolean = true,
        runtime: JSONObject? = null,
    ): FolkZygiskStatus {
        val json = JSONObject()
            .put("schema_version", 1)
            .put("enabled", enabled)
            .put("engine_available", engine)
            .put("enable_blockers", org.json.JSONArray())
            .put(
                "external_providers",
                org.json.JSONArray().apply { external.forEach(::put) },
            )
            .put("injection_state", state)
            .put("reboot_required", JSONObject.NULL)
            .put("startup_failures", failures)
            .put("startup_blocked", blocked)
            .put("startup_failure_code", code ?: JSONObject.NULL)
            .put("startup_generation", 4)
            .put("runtime", runtime ?: JSONObject.NULL)
            .put(
                "engine",
                JSONObject()
                    .put("installed_version", "v")
                    .put("matches_embedded_assets", matches ?: JSONObject.NULL)
                    .put("can_install", canInstall),
            )
            .put("modules", org.json.JSONArray())
        return FolkZygiskStatus.fromJson(json)
    }

    private fun runtime(injected: Boolean = true, supported: Boolean = true) = JSONObject(
        """{"schema_version":1,"boot_id":"b","monitor_pid":1,"monitor_start_ticks":1,
        "ready":true,"tracing_state":0,"reason":"","abis":{
          "64":{"supported":$supported,"daemon_running":true,"daemon_pid":2,
            "daemon_start_ticks":2,"zygote_pid":3,"zygote_start_ticks":3,
            "injected":$injected,"reason":""},
          "32":{"supported":false,"daemon_running":false,"daemon_pid":-1,
            "daemon_start_ticks":0,"zygote_pid":0,"zygote_start_ticks":0,
            "injected":false,"reason":""}}}""",
    )

    @Test
    fun injectionWinsOverSelection() {
        val injected = status(state = "injected", runtime = runtime())
        assertEquals(Phase.Injected, mapStatus(injected, injected.runtime).phase)
        assertTrue(mapStatus(injected, injected.runtime).providing)
    }

    @Test
    fun externalProvidersTakePrecedence() {
        val external = status(enabled = false, external = listOf("rezygisk"))
        val panel = mapStatus(external, null)
        assertEquals(Phase.External, panel.phase)
        assertFalse(panel.canToggle)
    }

    @Test
    fun blockedStartupOffersRecoveryAndReset() {
        val blocked = status(enabled = false, blocked = true, failures = 3, code = "readiness_timeout")
        val panel = mapStatus(blocked, null)
        assertEquals(Phase.Protected, panel.phase)
        assertEquals(listOf(PanelAction.Recover, PanelAction.Reset), panel.actions)
        assertFalse(panel.canToggle)
    }

    @Test
    fun installIsOnlyOfferedWhileNoRuntimeIsActive() {
        val missing = status(engine = false, state = "unverified", canInstall = true)
        assertEquals(listOf(PanelAction.Install), mapStatus(missing, null).actions)
        val live = status(matches = false, runtime = runtime(injected = false))
        // A stale-but-live runtime blocks installation.
        assertFalse(PanelAction.Install in mapStatus(live, live.runtime).actions)
    }

    @Test
    fun pendingRestartIsShownForEnabledSelection() {
        val pending = status(enabled = true).copy(pendingRestart = true)
        assertEquals(Phase.Pending, mapStatus(pending, null).phase)
    }

    @Test
    fun disabledUpdateMissingAndFailedPhasesAreDistinct() {
        assertEquals(
            Phase.Disabled,
            mapStatus(status(enabled = false, engine = true, state = "unverified"), null).phase,
        )
        assertEquals(
            Phase.Update,
            mapStatus(status(enabled = false, matches = false), null).phase,
        )
        assertEquals(
            Phase.Missing,
            mapStatus(status(enabled = false, engine = false, state = "unverified"), null).phase,
        )
        assertEquals(
            Phase.Failed,
            mapStatus(status(enabled = false, state = "failed"), null).phase,
        )
        assertEquals(
            Phase.Unverified,
            mapStatus(status(enabled = true, state = "unverified"), null).phase,
        )
    }

    @Test
    fun partialInjectionKeepsRuntimeDetails() {
        val partial = status(state = "partial", runtime = runtime())
        val panel = mapStatus(partial, partial.runtime)
        assertEquals(Phase.Partial, panel.phase)
        assertTrue(panel.providing)
    }

    @Test
    fun unsupportedAbiIsReportedWithoutInjectionClaim() {
        val disabled = status(state = "starting", runtime = runtime(injected = false, supported = false))
        val panel = mapStatus(disabled, disabled.runtime)
        assertEquals(Phase.Starting, panel.phase)
        assertEquals("64", panel.abis.first().bits)
        assertEquals(null, panel.abis.first().daemonPid)
    }
}
