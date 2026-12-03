package me.bmax.apatch.data.backup

data class BackupPlan(
    val localEnabled: Boolean,
    val webDavEnabled: Boolean,
    val modules: Boolean,
    val allowlist: Boolean,
    val partitions: Set<String>,
) {
    val kinds: Set<BackupKind> = buildSet {
        if (modules) add(BackupKind.MODULE)
        if (allowlist) add(BackupKind.ALLOWLIST)
        if (partitions.isNotEmpty()) add(BackupKind.BOOT)
    }

    val hasTarget: Boolean get() = localEnabled || webDavEnabled

    val hasContent: Boolean get() = kinds.isNotEmpty()
}
