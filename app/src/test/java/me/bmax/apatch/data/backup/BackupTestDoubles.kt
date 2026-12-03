package me.bmax.apatch.data.backup

class InMemoryBackupStorage(private val label: String = "memory") : BackupStorage {

    val files: MutableMap<String, ByteArray> = LinkedHashMap()

    var putFailure: ((relativePath: String) -> Throwable?)? = null

    var listFailure: Throwable? = null

    override suspend fun test(): Result<Unit> = Result.success(Unit)

    override suspend fun put(relativePath: String, bytes: ByteArray): Result<Unit> {
        putFailure?.invoke(relativePath)?.let { return Result.failure(it) }
        files[relativePath] = bytes
        return Result.success(Unit)
    }

    override suspend fun get(relativePath: String): Result<ByteArray> {
        val bytes = files[relativePath]
            ?: return Result.failure(NoSuchElementException("missing: $relativePath"))
        return Result.success(bytes)
    }

    override suspend fun list(prefix: String): Result<List<RemoteEntry>> {
        listFailure?.let { return Result.failure(it) }
        return Result.success(
            files
                .filterKeys { it.startsWith(prefix) }
                .map { (path, bytes) ->
                    RemoteEntry(relativePath = path, sizeBytes = bytes.size.toLong(), sha256 = bytes.sha256())
                },
        )
    }

    override suspend fun delete(relativePath: String): Result<Unit> {
        files.remove(relativePath)
        return Result.success(Unit)
    }

    override fun toString(): String = label
}

class FakeBackupSource(
    override val kind: BackupKind,
    private val artifacts: List<BackupArtifact> = emptyList(),
    private val entries: List<BackupEntry> = emptyList(),
    private val exportFailure: Throwable? = null,
) : BackupSource {

    var restoreCount: Int = 0
        private set

    var lastRestored: BackupEntry? = null
        private set

    var lastRestoredContent: BackupContent? = null
        private set

    override suspend fun list(): Result<List<BackupEntry>> = Result.success(entries)

    override suspend fun export(): Result<List<BackupArtifact>> {
        exportFailure?.let { return Result.failure(it) }
        return Result.success(artifacts)
    }

    override suspend fun restore(entry: BackupEntry, content: BackupContent): Result<Unit> {
        restoreCount++
        lastRestored = entry
        lastRestoredContent = content
        return Result.success(Unit)
    }

    override suspend fun delete(entry: BackupEntry): Result<Unit> = Result.success(Unit)

    override fun toString(): String = "source:${kind.value}"
}
