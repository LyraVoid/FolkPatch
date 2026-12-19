package me.bmax.apatch.ui.component.security

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import me.bmax.apatch.data.security.SecurityRepository
import me.bmax.apatch.data.security.SecurityState
import me.bmax.apatch.data.security.SecurityTarget

interface AppAuthenticator {
    fun isProtected(target: SecurityTarget): Boolean
    suspend fun require(target: SecurityTarget, fresh: Boolean = false): Boolean
    suspend fun setEnabled(enabled: Boolean): Boolean
    suspend fun setTargetProtected(target: SecurityTarget, protected: Boolean): Boolean
    fun invalidate()
}

val LocalAppAuthenticator = staticCompositionLocalOf<AppAuthenticator> {
    error("Authentication host not provided")
}

/** Platform-free policy coordinator, owned and called on the host's main dispatcher. */
class AppAuthenticatorImpl(
    private val repository: SecurityRepository,
    private val elapsedRealtime: () -> Long,
    private val isForeground: () -> Boolean,
    private val canAuthenticate: () -> Boolean = { true },
    private val authenticate: suspend () -> Boolean,
) : AppAuthenticator {
    private val mutex = Mutex()
    private val verifiedAt = mutableMapOf<SecurityTarget, Long>()
    private var revision = -1L
    private var generation = 0L

    override suspend fun setEnabled(enabled: Boolean): Boolean = mutex.withLock {
        repository.initialize()
        syncRevision()
        val state = repository.state.value
        if (state.storageError || !isForeground()) return@withLock false
        if (enabled && !canAuthenticate()) return@withLock false
        if (state.config.enabled == enabled) return@withLock true
        val token = generation
        if (!unchanged(token, state)) return@withLock false
        val saved = repository.updateConfig(state.config.withEnabled(enabled))
        invalidate()
        saved
    }

    override suspend fun setTargetProtected(target: SecurityTarget, protected: Boolean): Boolean =
        mutex.withLock {
            repository.initialize()
            syncRevision()
            val state = repository.state.value
            if (state.storageError || !isForeground()) return@withLock false
            if (protected && !canAuthenticate()) return@withLock false
            if (state.config.isProtected(target) == protected) return@withLock true
            val token = generation
            if (!unchanged(token, state)) return@withLock false
            val saved = repository.updateConfig(state.config.withTarget(target, protected))
            invalidate()
            saved
        }

    override fun invalidate() {
        generation++
        verifiedAt.clear()
    }

    override fun isProtected(target: SecurityTarget): Boolean {
        val state = repository.state.value
        return !state.loaded || state.storageError || state.config.isProtected(target)
    }

    override suspend fun require(target: SecurityTarget, fresh: Boolean): Boolean = mutex.withLock {
        repository.initialize()
        syncRevision()
        val state = repository.state.value
        if (state.storageError || !isForeground()) return@withLock false
        if (!state.config.isProtected(target)) return@withLock true
        val now = elapsedRealtime()
        val cached = verifiedAt[target]
        if (!fresh && cached != null && now >= cached && now - cached < CACHE_MILLIS) return@withLock true
        // A failed fresh attempt must not fall back onto an older grant for the same target.
        verifiedAt.remove(target)
        val token = generation
        val success = authenticate()
        if (!success || !unchanged(token, state)) return@withLock false
        verifiedAt[target] = elapsedRealtime()
        true
    }

    private fun unchanged(token: Long, state: SecurityState) =
        isForeground() && token == generation && repository.state.value.revision == state.revision &&
            !repository.state.value.storageError

    private fun syncRevision() {
        if (revision != repository.state.value.revision) {
            invalidate()
            revision = repository.state.value.revision
        }
    }

    companion object {
        const val CACHE_MILLIS = 30_000L
    }
}
