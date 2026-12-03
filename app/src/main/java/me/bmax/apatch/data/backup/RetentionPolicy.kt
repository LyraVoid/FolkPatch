package me.bmax.apatch.data.backup

object RetentionPolicy {

    fun prune(entries: List<BackupEntry>, keepPerModule: Int): List<BackupEntry> {
        val keep = keepPerModule.coerceAtLeast(1)
        return entries
            .groupBy { groupKey(it) }
            .values
            .flatMap { group ->
                group.sortedWith(
                    compareByDescending<BackupEntry> { it.createdAtEpochMs }
                        .thenByDescending { it.relativePath },
                ).drop(keep)
            }
    }

    fun pruneOlderThan(
        entries: List<BackupEntry>,
        cutoffEpochMs: Long,
        keepLatestPerModule: Boolean = true,
    ): List<BackupEntry> {
        val protectedEntries = if (keepLatestPerModule) {
            entries.groupBy { groupKey(it) }.values.mapNotNull { group ->
                group.maxWithOrNull(
                    compareBy<BackupEntry> { it.createdAtEpochMs }.thenBy { it.relativePath },
                )
            }.toSet()
        } else {
            emptySet()
        }
        return entries.filter { it.createdAtEpochMs < cutoffEpochMs && it !in protectedEntries }
    }

    private fun groupKey(entry: BackupEntry): String = when (entry.kind) {
        BackupKind.MODULE -> "module:${entry.moduleId.orEmpty()}"
        BackupKind.ALLOWLIST, BackupKind.BOOT -> "kind:${entry.kind.value}"
    }
}
