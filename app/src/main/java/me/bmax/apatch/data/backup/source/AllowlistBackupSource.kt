package me.bmax.apatch.data.backup.source

import java.io.File
import me.bmax.apatch.data.backup.BackupArtifact
import me.bmax.apatch.data.backup.BackupContent
import me.bmax.apatch.data.backup.BackupEntry
import me.bmax.apatch.data.backup.BackupKind
import me.bmax.apatch.data.backup.BackupOrigin
import me.bmax.apatch.data.backup.BackupSource
import me.bmax.apatch.data.backup.AllowlistDocument
import me.bmax.apatch.data.backup.allowlistFileName
import me.bmax.apatch.data.backup.backupResult
import me.bmax.apatch.data.backup.sha256

interface AllowlistAccess {

    suspend fun exportDocument(): Result<AllowlistDocument>

    suspend fun applyDocument(document: AllowlistDocument): Result<Unit>
}

class AllowlistBackupSource(
    private val access: AllowlistAccess,
    private val clock: () -> Long = System::currentTimeMillis,
) : BackupSource {

    override val kind: BackupKind = BackupKind.ALLOWLIST

    override suspend fun list(): Result<List<BackupEntry>> = access.exportDocument().map { document ->
        val bytes = document.toJson().toByteArray(Charsets.UTF_8)
        listOf(
            BackupEntry(
                id = "allowlist",
                kind = kind,
                displayName = "allowlist",
                sizeBytes = bytes.size.toLong(),
                source = BackupOrigin.EXPORTED,
            ),
        )
    }

    override suspend fun export(): Result<List<BackupArtifact>> = backupResult {
        val document = access.exportDocument().getOrThrow()
        // An empty document is rejected on restore, so writing one would leave an unusable backup.
        if (document.entries.isEmpty()) return@backupResult emptyList()
        val bytes = document.toJson().toByteArray(Charsets.UTF_8)
        val fileName = allowlistFileName(clock())
        listOf(
            BackupArtifact(
                kind = kind,
                moduleId = null,
                fileName = fileName,
                metaFileName = null,
                sha256 = bytes.sha256(),
                metaJson = null,
                bytes = bytes,
            ),
        )
    }

    override suspend fun restore(entry: BackupEntry, content: BackupContent): Result<Unit> = backupResult {
        val text = content.open().use { it.readBytes() }.toString(Charsets.UTF_8)
        val document = AllowlistDocument.fromJson(text).getOrThrow()
        access.applyDocument(document).getOrThrow()
    }

    override suspend fun delete(entry: BackupEntry): Result<Unit> = Result.success(Unit)
}
