package me.bmax.apatch.data.backup

data class BackupFailure(
    val operation: String,
    val path: String,
    val storage: String,
    val cause: Throwable,
)

data class BackupRunResult(
    val kind: BackupKind,
    val written: List<String> = emptyList(),
    val skipped: List<String> = emptyList(),
    val failures: List<BackupFailure> = emptyList(),
) {
    val isSuccess: Boolean get() = failures.isEmpty()

    val isPartial: Boolean get() = failures.isNotEmpty() && written.isNotEmpty()

    val isFailure: Boolean get() = failures.isNotEmpty() && written.isEmpty()
}

class BackupEngine(
    private val sources: BackupSourceRegistry,
    private val storages: List<BackupStorage>,
) {

    suspend fun backup(kind: BackupKind): BackupRunResult {
        val source = sources.sourceFor(kind)
            ?: return BackupRunResult(
                kind = kind,
                failures = listOf(
                    BackupFailure(
                        operation = "source",
                        path = "",
                        storage = "registry",
                        cause = IllegalStateException("no backup source registered for $kind"),
                    ),
                ),
            )

        val artifacts = source.export().getOrElse { error ->
            return BackupRunResult(
                kind = kind,
                failures = listOf(BackupFailure("export", "", source.toString(), error)),
            )
        }

        val written = mutableListOf<String>()
        val skipped = mutableListOf<String>()
        val failures = mutableListOf<BackupFailure>()
        val artifactsByDirectory = artifacts.groupBy { directoryOf(kind, it) }

        try {
            for (storage in storages) {
                val storageName = storage.toString()
                for ((directory, group) in artifactsByDirectory) {
                    val listingResult = storage.list(directory)
                    val listing = listingResult.getOrNull()
                    if (listing == null) {
                        failures += BackupFailure(
                            operation = "list",
                            path = directory,
                            storage = storageName,
                            cause = listingResult.exceptionOrNull()
                                ?: IllegalStateException("listing $directory failed"),
                        )
                        continue
                    }
                    val existingByPath = listing.associate { it.relativePath to it.sha256 }
                    for (artifact in group) {
                        val path = remotePathFor(kind, artifact.moduleId, artifact.fileName)
                        if (DuplicatePolicy.isDuplicate(existingByPath, path, artifact.sha256)) {
                            skipped += path
                            continue
                        }
                        val putResult = storage.put(path, artifact.content)
                        if (putResult.isFailure) {
                            failures += BackupFailure("put", path, storageName, requireNotNull(putResult.exceptionOrNull()))
                            continue
                        }
                        written += path
                        val metaFileName = artifact.metaFileName
                        val metaJson = artifact.metaJson
                        if (metaFileName != null && metaJson != null) {
                            val metaPath = "$directory/$metaFileName"
                            storage.put(metaPath, metaJson.toByteArray(Charsets.UTF_8)).fold(
                                onSuccess = { written += metaPath },
                                onFailure = { failures += BackupFailure("put", metaPath, storageName, it) },
                            )
                        }
                    }
                }
            }
        } finally {
            artifacts.forEach { it.file?.delete() }
        }
        return BackupRunResult(kind = kind, written = written, skipped = skipped, failures = failures)
    }

    suspend fun restore(kind: BackupKind, entry: BackupEntry, storage: BackupStorage): Result<Unit> {
        val source = sources.sourceFor(kind)
            ?: return Result.failure(IllegalStateException("no backup source registered for $kind"))
        val content = storage.open(entry.relativePath).getOrElse { return Result.failure(it) }
        return try {
            if (entry.sha256.isNotBlank() && content.sha256() != entry.sha256) {
                return Result.failure(IllegalStateException("backup checksum mismatch: ${entry.relativePath}"))
            }
            source.restore(entry, content)
        } finally {
            if (content is BackupContent.FileRef) content.file().delete()
        }
    }

    private fun directoryOf(kind: BackupKind, artifact: BackupArtifact): String =
        remotePathFor(kind, artifact.moduleId, artifact.fileName).substringBeforeLast('/')
}
