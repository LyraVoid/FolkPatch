package me.bmax.apatch.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupDocumentsTest {

    @Test
    fun moduleSidecarRoundTrips() {
        val meta = ModuleBackupMeta(
            moduleId = "demo",
            name = "Demo",
            versionName = "1.0",
            versionCode = 1,
            author = "someone",
            metamodule = false,
            originalFileName = "demo.zip",
            sizeBytes = 128,
            sha256 = "abc",
            source = BackupOrigin.ARCHIVED_INSTALLER,
            createdAt = "2026-01-01T00:00:00Z",
        )
        val parsed = ModuleBackupMeta.fromJson(meta.toJson()).getOrThrow()
        assertEquals(meta, parsed)
    }

    @Test
    fun bootSidecarDefaultsToAManualTrigger() {
        val json = BootBackupMeta(
            partition = "boot",
            sha1 = "abc",
            sizeBytes = 1,
            device = "dev",
            fingerprint = "fp",
            createdAt = "2026-01-01T00:00:00Z",
        ).toJson().replace("""
  "trigger": "manual",""", "")
        assertEquals(BackupTrigger.MANUAL, BootBackupMeta.fromJson(json).getOrThrow().trigger)
    }

    @Test
    fun aForeignSchemaIsRejected() {
        val failure = ModuleBackupMeta.fromJson("""{"schema":"other","version":1}""")
        assertTrue(failure.isFailure)
        val error = failure.exceptionOrNull() as BackupFormatException
        assertEquals(BackupFormatError.UNSUPPORTED_SCHEMA, error.error)
    }

    @Test
    fun allowlistRejectsAnEmptyDocument() {
        val failure = AllowlistDocument.fromJson(
            """{"schema":"${ALLOWLIST_SCHEMA}","version":1,"entries":[]}""",
        )
        assertTrue(failure.isFailure)
        assertEquals(
            BackupFormatError.EMPTY,
            (failure.exceptionOrNull() as BackupFormatException).error,
        )
    }

    @Test
    fun allowlistRoundTripsEntries() {
        val document = AllowlistDocument(
            exportedAt = "2026-01-01T00:00:00Z",
            appVersion = "",
            entries = listOf(
                AllowlistEntryDto(
                    packageName = "com.example",
                    exclude = 0,
                    allow = 1,
                    uid = 10001,
                    toUid = 0,
                    scontext = "u:r:su:s0",
                ),
            ),
        )
        val parsed = AllowlistDocument.fromJson(document.toJson()).getOrThrow()
        assertEquals(document.entries, parsed.entries)
    }

    @Test
    fun manifestRejectsAnUnknownKind() {
        val failure = BackupManifest.fromJson(
            """{"schema":"${BACKUP_MANIFEST_SCHEMA}","version":1,"entries":[{"path":"x","kind":"nope"}]}""",
        )
        assertTrue(failure.isFailure)
        assertEquals(
            BackupFormatError.INVALID_FIELD,
            (failure.exceptionOrNull() as BackupFormatException).error,
        )
    }
}
