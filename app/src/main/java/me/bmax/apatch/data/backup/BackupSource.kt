package me.bmax.apatch.data.backup

interface BackupSource {

    val kind: BackupKind

    suspend fun list(): Result<List<BackupEntry>>

    suspend fun export(): Result<List<BackupArtifact>>

    suspend fun restore(entry: BackupEntry, content: BackupContent): Result<Unit>

    suspend fun delete(entry: BackupEntry): Result<Unit>
}

class BackupSourceRegistry(sources: List<BackupSource>) {

    private val byKind: Map<BackupKind, BackupSource> = sources.associateBy { it.kind }

    fun sourceFor(kind: BackupKind): BackupSource? = byKind[kind]

    val kinds: Set<BackupKind> get() = byKind.keys
}
