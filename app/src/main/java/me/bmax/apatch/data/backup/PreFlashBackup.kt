package me.bmax.apatch.data.backup

import java.io.File
import kotlinx.coroutines.CancellationException
import me.bmax.apatch.apApp
import me.bmax.apatch.data.backup.device.KeystoreSecretStore
import me.bmax.apatch.data.backup.device.PackageConfigAllowlistAccess
import me.bmax.apatch.data.backup.device.RootModuleAccess
import me.bmax.apatch.data.backup.device.RootPartitionAccess
import me.bmax.apatch.data.backup.local.LocalBackupStorage
import me.bmax.apatch.data.backup.source.AllowlistAccess
import me.bmax.apatch.data.backup.source.AllowlistBackupSource
import me.bmax.apatch.data.backup.source.ModuleAccess
import me.bmax.apatch.data.backup.source.ModuleBackupSource
import me.bmax.apatch.data.backup.source.ModuleInstaller
import me.bmax.apatch.data.backup.source.PartitionAccess
import me.bmax.apatch.data.backup.source.PartitionBackupSource
import me.bmax.apatch.data.backup.source.collectKnownStockSha1
import me.bmax.apatch.ui.theme.BackupConfig

class PreFlashBackup(
    private val secrets: SecretStore = KeystoreSecretStore(apApp),
    private val partitionAccess: PartitionAccess = RootPartitionAccess(),
    private val moduleAccess: ModuleAccess = RootModuleAccess(),
    private val allowlistAccess: AllowlistAccess = PackageConfigAllowlistAccess(),
    private val local: BackupStorage = LocalBackupStorage(apApp),
) {
    suspend fun run(
        kinds: Set<BackupKind>,
        extraPartitions: Set<String> = emptySet(),
        moduleInstallers: List<ModuleInstaller> = emptyList(),
        onLog: (String) -> Unit = {},
        slotSuffix: String? = null,
    ): Boolean {
        if (kinds.isEmpty() || !BackupConfig.backupBeforeFlash) return false

        val plan = plan()
        var tempDir: File? = null
        return try {
            val storages = buildStorages(plan)
            if (storages.isEmpty()) {
                onLog("Pre-flash backup skipped: no destination enabled")
                return false
            }
            val workspace = File.createTempFile("backup-preflash-", "", apApp.cacheDir)
            tempDir = workspace
            check(workspace.delete() && workspace.mkdir()) { "Could not create backup workspace" }
            val knownStockSha1 = collectKnownStockSha1(storages)
            val selectedKinds = kinds.intersect(plan.kinds).toMutableSet()
            if (BackupKind.BOOT in kinds && extraPartitions.isNotEmpty()) selectedKinds += BackupKind.BOOT
            val sources = buildSources(
                selectedKinds,
                plan.partitions + extraPartitions,
                workspace,
                knownStockSha1,
                moduleInstallers,
                slotSuffix,
            )
            if (sources.kinds.isEmpty()) return false

            val engine = BackupEngine(sources, storages)
            for (kind in sources.kinds) {
                onLog("Backing up ${kind.value} before flashing…")
                val result = engine.backup(kind)
                result.failures.forEach { onLog("Backup failed for ${it.path}: ${it.cause.message}") }
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A failed backup must never abort the flash it was protecting.
            onLog("Pre-flash backup failed: ${e.message ?: e.toString()}")
            false
        } finally {
            tempDir?.deleteRecursively()
        }
    }

    private fun plan() = BackupPlan(
        localEnabled = BackupConfig.localEnabled,
        webDavEnabled = BackupConfig.isBackupEnabled,
        modules = BackupConfig.modulesEnabled,
        allowlist = BackupConfig.allowlistEnabled,
        partitions = BackupConfig.partitions,
    )

    private fun buildStorages(plan: BackupPlan): List<BackupStorage> = buildList {
        if (plan.localEnabled) add(local)
        if (plan.webDavEnabled) {
            webDavBackupStorage(
                secrets,
                BackupConfig.webdavUrl,
                BackupConfig.webdavUsername,
                BackupConfig.webdavPath,
            )?.let { add(it) }
        }
    }

    private suspend fun buildSources(
        kinds: Set<BackupKind>,
        partitions: Set<String>,
        tempDir: File,
        knownStockSha1: Set<String>,
        moduleInstallers: List<ModuleInstaller>,
        slotSuffix: String?,
    ): BackupSourceRegistry {
        val sources = mutableListOf<BackupSource>()
        if (BackupKind.MODULE in kinds && moduleInstallers.isNotEmpty()) {
            sources += ModuleBackupSource(moduleAccess, tempDir, moduleInstallers)
        }
        if (BackupKind.ALLOWLIST in kinds) sources += AllowlistBackupSource(allowlistAccess)
        if (BackupKind.BOOT in kinds) {
            val available = partitionAccess.availablePartitions().getOrDefault(emptyList()).toSet()
            val selected = partitions.intersect(available)
            if (selected.isNotEmpty()) {
                sources += PartitionBackupSource(
                    access = partitionAccess,
                    partitions = selected.toList(),
                    tempDir = tempDir,
                    trigger = BackupTrigger.PRE_FLASH,
                    knownStockSha1 = knownStockSha1,
                    slotSuffix = slotSuffix,
                )
            }
        }
        return BackupSourceRegistry(sources)
    }
}
