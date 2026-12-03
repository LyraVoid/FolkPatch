package me.bmax.apatch.mount

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.util.rootShellForResult
import org.json.JSONObject

enum class FolkMountMode(val token: String) {
    AUTO("auto"),
    BUILTIN("builtin"),
    METAMODULE("metamodule"),
    OFF("off");

    companion object {
        fun fromToken(token: String?): FolkMountMode? =
            entries.firstOrNull { it.token == token }
    }
}

enum class FolkMountProvider(val token: String) {
    BUILTIN("builtin"),
    METAMODULE("metamodule"),
    NONE("none");

    companion object {
        fun fromToken(token: String?): FolkMountProvider? =
            entries.firstOrNull { it.token == token }
    }
}

data class FolkMountStatus(
    val configuredMode: FolkMountMode,
    val nextProvider: FolkMountProvider?,
    val metamoduleId: String?,
    val metamoduleEnabled: Boolean,
    val bootId: String?,
    val bootProvider: FolkMountProvider?,
    val bootResult: String,
    val error: String?,
) {
    companion object {
        const val SCHEMA_VERSION = 1

        fun fromJson(json: JSONObject): FolkMountStatus {
            val schema = json.optInt("schema_version", -1)
            check(schema == SCHEMA_VERSION) {
                "unsupported folk mount schema_version $schema"
            }
            val configuredMode = FolkMountMode.fromToken(json.optStringOrNull("configured_mode"))
                ?: error("folk mount status has no valid configured_mode")
            return FolkMountStatus(
                configuredMode = configuredMode,
                nextProvider = FolkMountProvider.fromToken(json.optStringOrNull("next_provider")),
                metamoduleId = json.optStringOrNull("metamodule_id"),
                metamoduleEnabled = json.optBoolean("metamodule_enabled", false),
                bootId = json.optStringOrNull("boot_id"),
                bootProvider = FolkMountProvider.fromToken(json.optStringOrNull("boot_provider")),
                bootResult = json.optString("boot_result", "unknown"),
                error = json.optStringOrNull("error"),
            )
        }
    }
}

private fun JSONObject.optStringOrNull(key: String): String? =
    if (isNull(key)) null else optString(key, "").takeIf { it.isNotEmpty() }

internal object FolkMountCli {
    fun status(): FolkMountStatus =
        FolkMountStatus.fromJson(JSONObject(run("mount status --json")))

    fun setMode(mode: FolkMountMode) {
        run("mount set-mode ${mode.token}")
    }

    private fun run(arguments: String): String {
        val result = rootShellForResult("${APApplication.APD_PATH} $arguments")
        check(result.isSuccess) {
            result.err.joinToString("\n").ifBlank { "apd: ${result.code}" }
        }
        return result.out.joinToString("\n")
    }
}

data class FolkMountUiState(
    val status: FolkMountStatus? = null,
    val busy: Boolean = false,
    val readError: Boolean = false,
    val message: Int? = null,
)

/** Single status source shared by the settings row and the home cards. */
object FolkMountStore {
    private val lock = Mutex()
    private val mutable = MutableStateFlow(FolkMountUiState())
    val state = mutable.asStateFlow()

    suspend fun refresh(mode: FolkMountMode? = null) {
        if (!lock.tryLock()) return
        val old = mutable.value
        try {
            mutable.value = old.copy(busy = true, message = null)
            val write = mode?.let { runCatching { withContext(Dispatchers.IO) { FolkMountCli.setMode(it) } } }
            val read = runCatching { withContext(Dispatchers.IO) { FolkMountCli.status() } }
            mutable.value = FolkMountUiState(
                status = read.getOrNull() ?: old.status,
                readError = read.isFailure,
                message = when {
                    write == null -> null
                    write.isFailure -> R.string.settings_folk_mount_write_failed
                    read.isFailure -> R.string.settings_folk_mount_read_failed
                    else -> null
                },
            )
        } finally {
            mutable.value = mutable.value.copy(busy = false)
            lock.unlock()
        }
    }
}
