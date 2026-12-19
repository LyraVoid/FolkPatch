package me.bmax.apatch.ui.component.security

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import me.bmax.apatch.data.security.SecurityConfig
import me.bmax.apatch.data.security.SecurityRepository
import me.bmax.apatch.data.security.SecurityState
import me.bmax.apatch.data.security.SecurityTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppAuthenticatorTest {
    private class Repository(state: SecurityState) : SecurityRepository {
        override val state = MutableStateFlow(state)
        override suspend fun initialize() = Unit
        override suspend fun updateConfig(config: SecurityConfig): Boolean {
            state.value = state.value.copy(config = config, revision = state.value.revision + 1)
            return true
        }
    }

    private fun repository(
        config: SecurityConfig = SecurityConfig.create(
            enabled = true,
            protectedTargets = setOf(SecurityTarget.MODULE_INSTALL, SecurityTarget.REBOOT),
        ),
    ) = Repository(SecurityState(loaded = true, config = config))

    private fun authenticator(
        repo: Repository,
        now: () -> Long = { 0L },
        foreground: () -> Boolean = { true },
        canAuthenticate: () -> Boolean = { true },
        authenticate: suspend () -> Boolean,
    ) = AppAuthenticatorImpl(repo, now, foreground, canAuthenticate, authenticate)

    @Test fun cacheIsTargetScopedExpiresAndFreshIgnoresIt() = runBlocking {
        var now = 0L
        var calls = 0
        val auth = authenticator(repository(), { now }) { calls++; true }
        assertTrue(auth.require(SecurityTarget.MODULE_INSTALL))
        assertTrue(auth.require(SecurityTarget.MODULE_INSTALL))
        assertEquals(1, calls)
        assertTrue(auth.require(SecurityTarget.REBOOT))
        assertEquals(2, calls)
        assertTrue(auth.require(SecurityTarget.MODULE_INSTALL, fresh = true))
        assertEquals(3, calls)
        now = 30_000L
        assertTrue(auth.require(SecurityTarget.MODULE_INSTALL))
        assertEquals(4, calls)
        auth.invalidate()
        assertTrue(auth.require(SecurityTarget.MODULE_INSTALL))
        assertEquals(5, calls)
    }

    @Test fun failureBackgroundAndStorageErrorNeverGrantAccess() = runBlocking {
        val repo = repository()
        var foreground = true
        var accepted = false
        val auth = authenticator(repo, foreground = { foreground }) { accepted }
        assertFalse(auth.require(SecurityTarget.MODULE_INSTALL))
        accepted = true
        assertTrue(auth.require(SecurityTarget.MODULE_INSTALL))
        foreground = false
        assertFalse(auth.require(SecurityTarget.MODULE_INSTALL, fresh = true))
        foreground = true
        repo.state.value = repo.state.value.copy(storageError = true, revision = 1)
        assertFalse(auth.require(SecurityTarget.MODULE_INSTALL, fresh = true))
        assertTrue(auth.isProtected(SecurityTarget.MODULE_INSTALL))
    }

    @Test fun invalidationDuringPromptRejectsSuccess() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val answer = CompletableDeferred<Boolean>()
        val auth = authenticator(repository()) {
            started.complete(Unit)
            answer.await()
        }
        val pending = async { auth.require(SecurityTarget.MODULE_INSTALL) }
        started.await()
        auth.invalidate()
        answer.complete(true)
        assertFalse(pending.await())
    }

    @Test fun theMasterSwitchOffMakesEveryTargetFree() = runBlocking {
        val repo = repository(
            SecurityConfig.create(
                enabled = false,
                protectedTargets = setOf(SecurityTarget.MODULE_INSTALL, SecurityTarget.REBOOT),
            ),
        )
        val auth = authenticator(repo) { error("Switch is off") }
        assertEquals(2, repo.state.value.config.protectedTargets.size)
        SecurityTarget.entries.forEach {
            assertFalse(auth.isProtected(it))
            assertTrue(auth.require(it, fresh = true))
        }
    }

    @Test fun targetSwitchesPersistWithoutPrompting() = runBlocking {
        val repo = repository(SecurityConfig.create(enabled = true))
        var calls = 0
        val auth = authenticator(repo) { calls++; true }
        assertTrue(auth.setTargetProtected(SecurityTarget.MODULE_INSTALL, true))
        assertTrue(repo.state.value.config.isProtected(SecurityTarget.MODULE_INSTALL))
        assertTrue(auth.setTargetProtected(SecurityTarget.MODULE_INSTALL, false))
        assertFalse(repo.state.value.config.isProtected(SecurityTarget.MODULE_INSTALL))
        assertEquals(0, calls)
    }

    @Test fun targetSwitchRequiresAnAnswerablePrompt() = runBlocking {
        val repo = repository(SecurityConfig.create(enabled = true))
        val auth = authenticator(repo, canAuthenticate = { false }) { error("Unexpected prompt") }
        assertFalse(auth.setTargetProtected(SecurityTarget.MODULE_INSTALL, true))
        assertFalse(repo.state.value.config.isProtected(SecurityTarget.MODULE_INSTALL))
    }

    @Test fun targetSwitchInvalidatesCachedAuthorization() = runBlocking {
        val repo = repository()
        var calls = 0
        val auth = authenticator(repo) { calls++; true }
        assertTrue(auth.require(SecurityTarget.MODULE_INSTALL))
        assertTrue(auth.setTargetProtected(SecurityTarget.MODULE_INSTALL, false))
        assertTrue(auth.require(SecurityTarget.MODULE_INSTALL))
        assertEquals(1, calls)
        assertTrue(auth.setTargetProtected(SecurityTarget.MODULE_INSTALL, true))
        assertTrue(auth.require(SecurityTarget.MODULE_INSTALL))
        assertEquals(2, calls)
    }

    @Test fun theMasterSwitchPersistsAndDropsGrants() = runBlocking {
        var calls = 0
        val repo = repository()
        val auth = authenticator(repo) { calls++; true }
        assertTrue(auth.require(SecurityTarget.MODULE_INSTALL))
        assertTrue(auth.setEnabled(false))
        assertFalse(repo.state.value.config.enabled)
        assertTrue(auth.require(SecurityTarget.MODULE_INSTALL))
        assertEquals(1, calls)
        assertTrue(auth.setEnabled(true))
        assertTrue(repo.state.value.config.enabled)
        assertTrue(auth.require(SecurityTarget.MODULE_INSTALL))
        assertEquals(2, calls)
        assertEquals(
            setOf(SecurityTarget.MODULE_INSTALL, SecurityTarget.REBOOT),
            repo.state.value.config.protectedTargets,
        )
    }

    @Test fun enablingTheMasterSwitchNeedsAnAnswerablePrompt() = runBlocking {
        for (foreground in listOf(true, false)) {
            val repo = repository(SecurityConfig.create())
            val auth = authenticator(repo, foreground = { foreground }, canAuthenticate = { false }) {
                error("Unexpected prompt")
            }
            assertFalse(auth.setEnabled(true))
            assertFalse(repo.state.value.config.enabled)
        }
    }

    @Test fun unavailableSessionRejectsPolicyChanges() = runBlocking {
        val repo = repository()
        var foreground = false
        val auth = authenticator(repo, foreground = { foreground }) { error("Unexpected prompt") }
        assertFalse(auth.setTargetProtected(SecurityTarget.MODULE_INSTALL, false))
        assertFalse(auth.setEnabled(false))
        foreground = true
        repo.state.value = repo.state.value.copy(storageError = true)
        assertFalse(auth.setTargetProtected(SecurityTarget.MODULE_INSTALL, false))
        assertTrue(repo.state.value.config.isProtected(SecurityTarget.MODULE_INSTALL))
    }

    @Test fun unprotectedTargetsNeverPrompt() = runBlocking {
        val auth = authenticator(repository(SecurityConfig.create(enabled = true))) { error("NONE must not prompt") }
        assertTrue(auth.require(SecurityTarget.MODULE_INSTALL, fresh = true))
        assertFalse(auth.isProtected(SecurityTarget.MODULE_INSTALL))
    }

    @Test fun concurrentRequestsAreSerializedAndCancelledPromptIsNotCached() = runBlocking {
        val firstStarted = CompletableDeferred<Unit>()
        val firstAnswer = CompletableDeferred<Boolean>()
        var calls = 0
        val auth = authenticator(repository()) {
            calls++
            if (calls == 1) {
                firstStarted.complete(Unit)
                firstAnswer.await()
            } else true
        }
        val first = async { auth.require(SecurityTarget.MODULE_INSTALL) }
        firstStarted.await()
        val second = async { auth.require(SecurityTarget.REBOOT) }
        first.cancel()
        first.join()
        assertTrue(second.await())
        assertEquals(2, calls)
        assertTrue(auth.require(SecurityTarget.MODULE_INSTALL))
        assertEquals(3, calls)
    }

    @Test fun freshRequestsNeverReuseAnEarlierGrant() = runBlocking {
        var calls = 0
        var accepted = true
        val auth = authenticator(repository()) { calls++; accepted }
        assertTrue(auth.require(SecurityTarget.MODULE_INSTALL, fresh = true))
        accepted = false
        assertFalse(auth.require(SecurityTarget.MODULE_INSTALL, fresh = true))
        assertEquals(2, calls)
        assertFalse(auth.require(SecurityTarget.MODULE_INSTALL))
        assertEquals(3, calls)
    }
}
