package me.bmax.apatch.sui

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import me.bmax.apatch.R

enum class SuiAction { Enable, Disable, Repair }

data class SuiUiState(
    val status: SuiStatus? = null,
    val busy: Boolean = false,
    val readError: Boolean = false,
    val managementAvailable: Boolean? = null,
    val message: Int? = null,
)

/** Single status source for the Function settings row. */
object SuiStore {
    private val lock = Mutex()
    private val mutable = MutableStateFlow(SuiUiState())
    val state = mutable.asStateFlow()

    suspend fun refresh(action: SuiAction? = null) {
        if (!lock.tryLock()) return
        val old = mutable.value
        try {
            if (action != null && old.busy) return
            mutable.value = old.copy(busy = action != null, message = null)
            val write = action?.let {
                when (it) {
                    SuiAction.Enable -> SuiRepository.setEnabled(true)
                    SuiAction.Disable -> SuiRepository.setEnabled(false)
                    SuiAction.Repair -> SuiRepository.repair()
                }
            }
            val read = readStatusWithRetry()
            val fresh = read.getOrNull()
            val management = if (fresh?.state == SuiStatus.STATE_ENABLED) {
                SuiRepository.probeManagement().isSuccess
            } else {
                null
            }
            val message = when {
                write?.isFailure == true -> R.string.sui_write_failed
                action == SuiAction.Enable && write?.isSuccess == true -> R.string.sui_reboot_required
                action == SuiAction.Disable && write?.isSuccess == true -> R.string.sui_disable_done
                action == SuiAction.Repair && write?.isSuccess == true -> R.string.sui_repair_done
                action == SuiAction.Repair && write?.isFailure == true -> R.string.sui_repair_failed
                else -> null
            }
            mutable.value = SuiUiState(
                status = fresh ?: old.status,
                busy = false,
                readError = read.isFailure,
                managementAvailable = management ?: old.managementAvailable,
                message = message,
            )
        } finally {
            lock.unlock()
        }
    }

    /** The root channel can still be coming up when the Function page opens right after launch. */
    private suspend fun readStatusWithRetry(): Result<SuiStatus> {
        var read = SuiRepository.status()
        repeat(2) {
            if (read.isSuccess) return read
            delay(700)
            read = SuiRepository.status()
        }
        return read
    }
}
