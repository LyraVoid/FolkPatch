package me.bmax.apatch.data.backup.source

import java.io.File
import me.bmax.apatch.data.backup.backupResult
import me.bmax.apatch.data.backup.BackupArtifact
import me.bmax.apatch.data.backup.BackupContent
import me.bmax.apatch.data.backup.BackupEntry
import me.bmax.apatch.data.backup.BackupKind
import me.bmax.apatch.data.backup.BackupOrigin
import me.bmax.apatch.data.backup.BackupSource
import me.bmax.apatch.data.backup.BackupStorage
import me.bmax.apatch.data.backup.BackupTrigger
import me.bmax.apatch.data.backup.BackupPaths
import me.bmax.apatch.data.backup.BOOT_MARKER_CURRENT
import me.bmax.apatch.data.backup.BOOT_MARKER_PATCHED
import me.bmax.apatch.data.backup.BOOT_MARKER_STOCK
import me.bmax.apatch.data.backup.BootBackupMeta
import me.bmax.apatch.data.backup.backupIsoTimestamp
import me.bmax.apatch.data.backup.bootBackupName
import me.bmax.apatch.data.backup.bootMetaFileName
import me.bmax.apatch.data.backup.digests
import me.bmax.apatch.data.backup.sanitizeSegment

data class DeviceInfo(val device: String, val fingerprint: String) {
    companion object {
        val UNKNOWN = DeviceInfo(device = "", fingerprint = "")
    }
}

interface PartitionAccess {

    suspend fun availablePartitions(): Result<List<String>>

    suspend fun readPartition(partition: String, target: File): Result<Unit>

    suspend fun writePartition(partition: String, source: File): Result<Unit>

    suspend fun deviceInfo(): Result<DeviceInfo>
}

class PartitionBackupSource(
    private val access: PartitionAccess,
    private val partitions: List<String>,
    private val tempDir: File,
    private val slotSuffix: String? = null,
    private val trigger: BackupTrigger = BackupTrigger.MANUAL,
    private val knownStockSha1: Set<String> = emptySet(),
    private val clock: () -> Long = System::currentTimeMillis,
) : BackupSource {

    override val kind: BackupKind = BackupKind.BOOT

    override suspend fun list(): Result<List<BackupEntry>> = access.availablePartitions().map { available ->
        available.filter { it in partitions }.map { partition ->
            val target = targetName(partition)
            BackupEntry(
                id = target,
                kind = kind,
                displayName = target,
                source = BackupOrigin.EXPORTED,
            )
        }
    }

    override suspend fun export(): Result<List<BackupArtifact>> = backupResult {
        val available = access.availablePartitions().getOrThrow()
        val device = access.deviceInfo().getOrElse { DeviceInfo.UNKNOWN }
        val createdAt = backupIsoTimestamp(clock())
        val created = mutableListOf<File>()
        try {
            available.filter { it in partitions }.map { partition ->
                val target = targetName(partition)
                val file = File(tempDir, "partition-${sanitizeSegment(target)}.img")
                created += file
                access.readPartition(target, file).getOrThrow()
                val digests = file.digests()
                val marker = resolveMarker(digests.sha1, trigger, knownStockSha1)
                val fileName = bootBackupName(target, digests.sha1, marker)
                val meta = BootBackupMeta(
                    partition = target,
                    sha1 = digests.sha1,
                    sizeBytes = file.length(),
                    device = device.device,
                    fingerprint = device.fingerprint,
                    createdAt = createdAt,
                    trigger = trigger,
                )
                BackupArtifact(
                    kind = kind,
                    moduleId = null,
                    fileName = fileName,
                    metaFileName = bootMetaFileName(fileName),
                    sha256 = digests.sha256,
                    metaJson = meta.toJson(),
                    file = file,
                )
            }
        } catch (e: Throwable) {
            created.forEach { it.delete() }
            throw e
        }
    }

    override suspend fun restore(entry: BackupEntry, content: BackupContent): Result<Unit> = backupResult {
        val temp = File.createTempFile("restore-", ".img", tempDir)
        try {
            content.open().use { input -> temp.outputStream().use { input.copyTo(it) } }
            access.writePartition(entry.id, temp).getOrThrow()
        } finally {
            temp.delete()
        }
    }

    override suspend fun delete(entry: BackupEntry): Result<Unit> = Result.success(Unit)

    private fun targetName(partition: String): String =
        if (slotSuffix.isNullOrEmpty() ||
            partition.endsWith("_a") ||
            partition.endsWith("_b")
        ) {
            partition
        } else {
            partition + slotSuffix
        }

    companion object {
        // Without a stock reference the image cannot be classified, so it stays "current".
        fun resolveMarker(
            sha1: String,
            trigger: BackupTrigger,
            knownStockSha1: Set<String>,
        ): String = when {
            sha1 in knownStockSha1 -> BOOT_MARKER_STOCK
            trigger == BackupTrigger.PRE_FLASH -> BOOT_MARKER_STOCK
            knownStockSha1.isEmpty() -> BOOT_MARKER_CURRENT
            else -> BOOT_MARKER_PATCHED
        }
    }
}

suspend fun collectKnownStockSha1(storages: Collection<BackupStorage>): Set<String> {
    val sha1s = mutableSetOf<String>()
    for (storage in storages) {
        val entries = storage.list(BackupPaths.BOOT_DIR).getOrNull() ?: continue
        for (entry in entries) {
            val fileName = entry.relativePath.substringAfterLast('/')
            if (BackupPaths.markerOf(fileName) != BOOT_MARKER_STOCK) continue
            BackupPaths.bootSha1Of(fileName)?.let { sha1s += it }
        }
    }
    return sha1s
}
