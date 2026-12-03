package me.bmax.apatch.data.backup

import kotlinx.coroutines.runBlocking
import me.bmax.apatch.data.backup.source.AllowlistAccess
import me.bmax.apatch.data.backup.source.AllowlistBackupSource
import org.junit.Assert.assertTrue
import org.junit.Test

class AllowlistBackupSourceTest {

    private class FixedAccess(private val document: AllowlistDocument) : AllowlistAccess {
        override suspend fun exportDocument(): Result<AllowlistDocument> = Result.success(document)
        override suspend fun applyDocument(document: AllowlistDocument): Result<Unit> = Result.success(Unit)
    }

    private fun document(entries: List<AllowlistEntryDto>) = AllowlistDocument(
        exportedAt = "",
        appVersion = "",
        entries = entries,
    )

    @Test
    fun anEmptyAllowlistWritesNothing() = runBlocking {
        val source = AllowlistBackupSource(FixedAccess(document(emptyList())))
        val artifacts = source.export().getOrThrow()
        assertTrue(artifacts.isEmpty())
    }

    @Test
    fun aPopulatedAllowlistWritesOneDocument() = runBlocking {
        val entry = AllowlistEntryDto(
            packageName = "com.example",
            exclude = 0,
            allow = 1,
            uid = 10001,
            toUid = 0,
            scontext = "u:r:su:s0",
        )
        val source = AllowlistBackupSource(FixedAccess(document(listOf(entry))), clock = { 0L })
        val artifacts = source.export().getOrThrow()
        assertTrue(artifacts.size == 1)
        assertTrue(artifacts.single().fileName == "allowlist-19700101_000000.json")
    }
}
