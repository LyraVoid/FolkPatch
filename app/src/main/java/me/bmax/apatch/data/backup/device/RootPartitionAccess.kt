package me.bmax.apatch.data.backup.device

import android.os.Process
import java.io.File
import me.bmax.apatch.data.backup.backupResult
import me.bmax.apatch.data.backup.source.DeviceInfo
import me.bmax.apatch.data.backup.source.PartitionAccess

class RootPartitionAccess : PartitionAccess {

    override suspend fun availablePartitions(): Result<List<String>> =
        backupResult { availablePartitionNames() }

    override suspend fun readPartition(partition: String, target: File): Result<Unit> = backupResult {
        val device = resolveDevice(partition)
        val result = runRootCommand(
            "busybox dd if=${shellQuote(device)} of=${shellQuote(target.absolutePath)} bs=1048576"
        )
        check(result.isSuccess) {
            "dd failed reading $partition: ${describe(result)}"
        }
        val path = shellQuote(target.absolutePath)
        // dd runs as root; the app needs to own the image to hash, upload and delete it.
        runRootCommand("busybox chown ${Process.myUid()} $path")
        runRootCommand("busybox chmod 600 $path")
        check(target.length() > 0L) { "empty image read for $partition" }
    }

    override suspend fun writePartition(partition: String, source: File): Result<Unit> = backupResult {
        check(source.length() > 0L) { "empty source image for $partition" }
        val device = resolveDevice(partition)
        val setReadWrite = runRootCommand("busybox blockdev --setrw ${shellQuote(device)}")
        check(setReadWrite.isSuccess) { "blockdev --setrw failed for $partition" }
        val result = runRootCommand(
            "busybox dd if=${shellQuote(source.absolutePath)} of=${shellQuote(device)} " +
                "bs=1048576 conv=notrunc"
        )
        check(result.isSuccess) {
            "dd failed writing $partition: ${describe(result)}"
        }
        runRootCommand("sync")
    }

    override suspend fun deviceInfo(): Result<DeviceInfo> = backupResult {
        DeviceInfo(
            device = getprop("ro.product.device"),
            fingerprint = getprop("ro.build.fingerprint"),
        )
    }

    private suspend fun availablePartitionNames(): List<String> {
        val slot = activeSlotSuffix()
        return PARTITION_ORDER.filter { partition ->
            BY_NAME_ROOTS.any { root -> isBlockDevice("$root/$partition$slot") }
        }
    }

    private suspend fun resolveDevice(partition: String): String {
        val slot = activeSlotSuffix()
        val names = if (partition.endsWith("_a") || partition.endsWith("_b")) {
            listOf(partition)
        } else {
            listOf(partition + slot, partition).distinct()
        }
        for (root in BY_NAME_ROOTS) {
            for (name in names) {
                val path = "$root/$name"
                if (isBlockDevice(path)) return path
            }
        }
        throw IllegalStateException("block device not found for partition: $partition")
    }

    private suspend fun activeSlotSuffix(): String {
        val slot = runRootCommand("getprop ro.boot.slot_suffix")
        return slot.out.firstOrNull()?.trim().orEmpty()
    }

    private suspend fun isBlockDevice(path: String): Boolean {
        val result = runRootCommand("[ -b ${shellQuote(path)} ] && echo yes")
        return result.out.any { it.trim() == "yes" }
    }

    private suspend fun getprop(key: String): String =
        runRootCommand("getprop $key").out.firstOrNull().orEmpty().trim()

    private fun describe(result: com.topjohnwu.superuser.Shell.Result): String =
        result.err.joinToString(" ").ifBlank { "exit ${result.code}" }

    private companion object {
        val BY_NAME_ROOTS = listOf("/dev/block/by-name", "/dev/block/bootdevice/by-name")

        val PARTITION_ORDER = listOf("boot", "init_boot", "vendor_boot")
    }
}
