package me.bmax.apatch.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPolicyTest {

    private fun entry(
        id: String,
        path: String,
        createdAt: Long,
        kind: BackupKind = BackupKind.MODULE,
        moduleId: String? = id,
    ) = BackupEntry(
        id = id,
        kind = kind,
        moduleId = moduleId,
        displayName = id,
        createdAtEpochMs = createdAt,
        relativePath = path,
    )

    @Test
    fun duplicateOnlyWhenTheHashMatches() {
        val existing = mapOf("a/file.zip" to "abc", "b/other.zip" to "def")
        assertTrue(DuplicatePolicy.isDuplicate(existing, "a/file.zip", "abc"))
        assertFalse(DuplicatePolicy.isDuplicate(existing, "a/file.zip", "xyz"))
        assertTrue(DuplicatePolicy.isDuplicate(existing, "c/new.zip", "def"))
        assertFalse(DuplicatePolicy.isDuplicate(existing, "c/new.zip", ""))
    }

    @Test
    fun aNullStoredHashOnlyMatchesOnTheSamePathViaOtherHashes() {
        val existing = mapOf<String, String?>("a/file.zip" to null)
        assertFalse(DuplicatePolicy.isDuplicate(existing, "a/file.zip", "abc"))
    }

    @Test
    fun pruneKeepsTheNewestPerModule() {
        val entries = listOf(
            entry("demo", "modules/demo/1.zip", 1),
            entry("demo", "modules/demo/2.zip", 2),
            entry("demo", "modules/demo/3.zip", 3),
            entry("other", "modules/other/1.zip", 1),
        )
        val pruned = RetentionPolicy.prune(entries, keepPerModule = 2)
        assertEquals(listOf("modules/demo/1.zip"), pruned.map { it.relativePath })
    }

    @Test
    fun pruneNeverEmptiesAGroup() {
        val entries = listOf(entry("demo", "modules/demo/1.zip", 1))
        assertTrue(RetentionPolicy.prune(entries, keepPerModule = 0).isEmpty())
    }

    @Test
    fun pruneOlderThanProtectsTheNewestOfEachGroup() {
        val entries = listOf(
            entry("demo", "modules/demo/old.zip", 1),
            entry("demo", "modules/demo/new.zip", 10),
            entry("list", "allowlist/old.json", 1, BackupKind.ALLOWLIST, null),
        )
        val pruned = RetentionPolicy.pruneOlderThan(entries, cutoffEpochMs = 5)
        assertEquals(listOf("modules/demo/old.zip"), pruned.map { it.relativePath })
    }
}
