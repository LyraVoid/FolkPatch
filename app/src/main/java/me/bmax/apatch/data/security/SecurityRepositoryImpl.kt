package me.bmax.apatch.data.security

import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** One application-scoped instance owns the policy. */
class SecurityRepositoryImpl(
    private val prefs: SharedPreferences,
    private val worker: CoroutineDispatcher = Dispatchers.IO,
    private val canAuthenticate: () -> Boolean = { true },
) : SecurityRepository {
    private val mutableState = MutableStateFlow(SecurityState())
    override val state = mutableState.asStateFlow()
    private val mutex = Mutex()

    override suspend fun initialize() = withContext(worker) {
        mutex.withLock { loadIfNeeded() }
    }

    override suspend fun updateConfig(config: SecurityConfig): Boolean = withContext(worker) {
        mutex.withLock {
            loadIfNeeded()
            if (state.value.storageError) return@withLock false
            currentCoroutineContext().ensureActive()
            persist(config)
        }
    }

    private fun loadIfNeeded() {
        if (state.value.loaded) return
        try {
            val decoded = decodeConfig(prefs.getString(KEY_CONFIG, null))
            // A device that cannot answer a prompt must not keep a policy it can never satisfy.
            val supported = canAuthenticate()
            val config = if (supported) decoded.config else SecurityConfig.create()
            mutableState.value = SecurityState(loaded = true, config = config)
            val retiredRecords = RETIRED_KEYS.any(prefs::contains)
            if (decoded.migrated || !supported || retiredRecords) {
                val editor = prefs.edit()
                RETIRED_KEYS.forEach(editor::remove)
                editor.putString(KEY_CONFIG, encodeConfig(config))
                if (!editor.commit()) mutableState.value = state.value.copy(storageError = true)
            }
        } catch (_: Exception) {
            mutableState.value = SecurityState(loaded = true, storageError = true)
        }
    }

    private fun persist(config: SecurityConfig): Boolean {
        val written = try {
            prefs.edit().putString(KEY_CONFIG, encodeConfig(config)).commit()
        } catch (_: Exception) {
            false
        }
        if (!written) {
            mutableState.value = state.value.copy(storageError = true, revision = state.value.revision + 1)
            return false
        }
        mutableState.value = SecurityState(
            loaded = true,
            config = config,
            revision = state.value.revision + 1,
        )
        return true
    }

    private fun encodeConfig(config: SecurityConfig): String {
        val targets = JSONArray()
        config.protectedTargets.forEach { targets.put(it.key) }
        return JSONObject()
            .put("version", CONFIG_VERSION)
            .put("enabled", config.enabled)
            .put("targets", targets)
            .toString()
    }

    private class Decoded(val config: SecurityConfig, val migrated: Boolean)

    private fun decodeConfig(raw: String?): Decoded {
        if (raw == null) return Decoded(SecurityConfig.create(), false)
        val json = JSONObject(raw)
        val version = requireNotNull(json.opt("version") as? Int) { "Invalid policy version" }
        require(version in 1..CONFIG_VERSION) { "Unsupported policy version" }
        if (version >= CONFIG_VERSION) {
            val enabled = requireNotNull(json.opt("enabled") as? Boolean) { "Invalid policy switch" }
            val stored = requireNotNull(json.optJSONArray("targets")) { "Invalid policy targets" }
            return Decoded(SecurityConfig.create(enabled, targetsOf(stored, ignoreRetired = false)), false)
        }
        if (version == 4) {
            val stored = requireNotNull(json.optJSONArray("targets")) { "Invalid policy targets" }
            val targets = targetsOf(stored, ignoreRetired = true)
            return Decoded(SecurityConfig.create(targets.isNotEmpty(), targets), true)
        }
        val methods = if (version == 1) LEGACY_METHODS_V1 else LEGACY_METHODS
        val default = requireNotNull(json.optString("default").takeIf(methods::contains)) {
            "Invalid policy default"
        }
        val overrides = mutableMapOf<SecurityTarget, String>()
        val stored = requireNotNull(json.optJSONObject("targets")) { "Invalid policy targets" }
        stored.keys().forEach { key ->
            val method = requireNotNull(stored.optString(key).takeIf(methods::contains)) {
                "Invalid policy override"
            }
            when {
                version < 3 && key == LEGACY_KEY_MODULE_MANAGE -> {
                    overrides[SecurityTarget.MODULE_UNINSTALL] = method
                    overrides[SecurityTarget.MODULE_DISABLE] = method
                }

                key in RETIRED_TARGETS || (version < 3 && key == LEGACY_KEY_SETTINGS) -> Unit
                else -> {
                    val target = requireNotNull(SecurityTarget.fromKey(key)) { "Unknown policy target" }
                    overrides[target] = method
                }
            }
        }
        val targets = SecurityTarget.entries.filterTo(mutableSetOf()) { target ->
            (overrides[target] ?: default) != METHOD_NONE
        }
        return Decoded(SecurityConfig.create(targets.isNotEmpty(), targets), true)
    }

    /** Targets retired from the list are dropped, while unknown entries invalidate the policy. */
    private fun targetsOf(stored: JSONArray, ignoreRetired: Boolean): Set<SecurityTarget> = buildSet {
        for (index in 0 until stored.length()) {
            val key = stored.optString(index)
            val target = SecurityTarget.fromKey(key)
            when {
                target != null -> add(target)
                ignoreRetired && key in RETIRED_TARGETS -> Unit
                else -> throw IllegalArgumentException("Unknown policy target")
            }
        }
    }

    companion object {
        const val PREFS_NAME = "authentication"
        private const val CONFIG_VERSION = 5
        private const val KEY_CONFIG = "config"
        private const val METHOD_NONE = "none"
        private const val LEGACY_KEY_MODULE_MANAGE = "module_manage"
        private const val LEGACY_KEY_SETTINGS = "settings"
        private const val KEY_PIN = "pin_record"
        private const val KEY_PATTERN = "pattern_record"
        private const val LEGACY_KEY_PASSWORD = "password_record"
        private val RETIRED_KEYS = listOf(KEY_PIN, KEY_PATTERN, LEGACY_KEY_PASSWORD)
        private val LEGACY_METHODS = setOf("none", "biometric", "pin", "pattern")
        private val LEGACY_METHODS_V1 = LEGACY_METHODS + "password"
        private val RETIRED_TARGETS = setOf("app_start", "theme_import")
    }
}
