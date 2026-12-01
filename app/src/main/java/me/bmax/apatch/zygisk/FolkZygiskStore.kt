package me.bmax.apatch.zygisk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.util.rootShellForResult
import org.json.JSONObject

/** Blocking access to the apd Zygisk surface. Call from a background dispatcher. */
object ZygiskCli {
    fun status(): FolkZygiskStatus =
        FolkZygiskStatus.fromJson(JSONObject(run("status --json")))

    fun execute(action: PanelAction) {
        run(
            when (action) {
                PanelAction.Enable -> "enable"
                PanelAction.Disable -> "disable"
                PanelAction.Install -> "install-engine"
                PanelAction.Recover -> "recover"
                PanelAction.Reset -> "reset-failures"
            },
        )
    }

    private fun run(arguments: String): String {
        val result = rootShellForResult("${APApplication.APD_PATH} zygisk $arguments")
        check(result.isSuccess) {
            result.err.joinToString("\n").ifBlank { "apd: ${result.code}" }
        }
        return result.out.joinToString("\n")
    }
}

data class FolkZygiskUiState(
    val status: FolkZygiskStatus? = null,
    val checked: Long? = null,
    val busy: Boolean = false,
    val readError: Boolean = false,
    val message: Int? = null,
) {
    val panel = status?.takeUnless { readError }?.let { mapStatus(it, it.runtime) }
}

/** Single status source shared by the settings row, the panel and the home cards. */
object FolkZygiskStore {
    private val lock = Mutex()
    private val mutable = MutableStateFlow(FolkZygiskUiState())
    val state = mutable.asStateFlow()
    private var pendingGeneration: Long? = null

    suspend fun refresh(action: PanelAction? = null) {
        if (!lock.tryLock()) return
        val old = mutable.value
        try {
            val allowed = action == null || when (action) {
                PanelAction.Enable, PanelAction.Disable -> old.panel?.canToggle == true
                else -> action in old.panel?.actions.orEmpty()
            }
            if (!allowed) return
            mutable.value = old.copy(busy = true, message = null)
            val write = action?.let {
                runCatching { withContext(Dispatchers.IO) { ZygiskCli.execute(it) } }
            }
            if (write?.isSuccess == true &&
                action in setOf(PanelAction.Enable, PanelAction.Disable, PanelAction.Recover)
            ) {
                pendingGeneration = old.status?.startupGeneration
            }
            val read = runCatching { withContext(Dispatchers.IO) { ZygiskCli.status() } }
            val fresh = read.getOrNull()?.let { it.copy(pendingRestart = pendingGeneration == it.startupGeneration) }
            mutable.value = FolkZygiskUiState(
                status = fresh ?: old.status,
                checked = System.currentTimeMillis(),
                readError = read.isFailure,
                message = when {
                    write == null -> null
                    write.isFailure -> R.string.folkzygisk_write_failed
                    read.isFailure -> R.string.folkzygisk_read_error
                    fresh?.pendingRestart == true || fresh?.rebootRequired == true ->
                        R.string.folkzygisk_reboot_required
                    else -> R.string.fz_saved
                },
            )
        } finally {
            mutable.value = mutable.value.copy(busy = false)
            lock.unlock()
        }
    }
}
