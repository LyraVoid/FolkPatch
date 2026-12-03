package me.bmax.apatch.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.apApp
import me.bmax.apatch.data.backup.BackupEngine
import me.bmax.apatch.data.backup.BackupEntry
import me.bmax.apatch.data.backup.BackupPaths
import me.bmax.apatch.data.backup.BackupSourceRegistry
import me.bmax.apatch.data.backup.BackupStorage
import me.bmax.apatch.data.backup.RemoteEntry
import me.bmax.apatch.data.backup.device.KeystoreSecretStore
import me.bmax.apatch.data.backup.device.PackageConfigAllowlistAccess
import me.bmax.apatch.data.backup.device.RootModuleAccess
import me.bmax.apatch.data.backup.device.RootPartitionAccess
import me.bmax.apatch.data.backup.local.LocalBackupStorage
import me.bmax.apatch.data.backup.source.AllowlistBackupSource
import me.bmax.apatch.data.backup.source.ModuleBackupSource
import me.bmax.apatch.data.backup.source.PartitionBackupSource
import me.bmax.apatch.data.backup.webDavBackupStorage
import me.bmax.apatch.ui.theme.BackupConfig

enum class BackupTarget { LOCAL, WEBDAV }

data class BackupListItem(
    val entry: BackupEntry,
    val target: BackupTarget,
    val sizeBytes: Long,
)

sealed interface BackupNotice {
    data class Restored(val name: String) : BackupNotice
    data class Deleted(val name: String) : BackupNotice
    data class Failed(val message: String) : BackupNotice
}

data class BackupListUiState(
    val loading: Boolean = true,
    val busy: Boolean = false,
    val items: List<BackupListItem> = emptyList(),
    val notice: BackupNotice? = null,
)

class BackupListViewModel(
    private val secrets: KeystoreSecretStore = KeystoreSecretStore(apApp),
    private val partitionAccess: RootPartitionAccess = RootPartitionAccess(),
    private val moduleAccess: RootModuleAccess = RootModuleAccess(),
    private val local: BackupStorage = LocalBackupStorage(apApp),
) : ViewModel() {

    private val webDav = webDavBackupStorage(
        secrets, BackupConfig.webdavUrl, BackupConfig.webdavUsername, BackupConfig.webdavPath,
    )

    private val mutable = MutableStateFlow(BackupListUiState())
    val state = mutable.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            mutable.update { it.copy(loading = true) }
            val items = withContext(Dispatchers.IO) {
                buildList {
                    addAll(local.list("").getOrDefault(emptyList()).toItems(BackupTarget.LOCAL))
                    webDav?.let { addAll(it.list("").getOrDefault(emptyList()).toItems(BackupTarget.WEBDAV)) }
                }
            }
            mutable.update { it.copy(loading = false, items = items) }
        }
    }

    fun restore(item: BackupListItem) {
        if (mutable.value.busy) return
        val storage = storageFor(item.target) ?: return
        mutable.update { it.copy(busy = true, notice = null) }
        viewModelScope.launch {
            try {
                val engine = BackupEngine(sources(), listOf(storage))
                withContext(Dispatchers.IO) {
                    engine.restore(item.entry.kind, item.entry, storage).getOrThrow()
                }
                mutable.update { it.copy(busy = false, notice = BackupNotice.Restored(item.entry.displayName)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutable.update { it.copy(busy = false, notice = BackupNotice.Failed(e.message ?: e.javaClass.simpleName)) }
            }
        }
    }

    fun delete(item: BackupListItem) {
        if (mutable.value.busy) return
        val storage = storageFor(item.target) ?: return
        mutable.update { it.copy(busy = true, notice = null) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    storage.delete(item.entry.relativePath).getOrThrow()
                    BackupPaths.metaPathOf(item.entry.relativePath)?.let { storage.delete(it).getOrThrow() }
                }
                mutable.update { it.copy(busy = false, notice = BackupNotice.Deleted(item.entry.displayName)) }
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                mutable.update { it.copy(busy = false, notice = BackupNotice.Failed(e.message ?: e.javaClass.simpleName)) }
            }
        }
    }

    fun clearNotice() {
        mutable.update { it.copy(notice = null) }
    }

    private fun storageFor(target: BackupTarget): BackupStorage? = when (target) {
        BackupTarget.LOCAL -> local
        BackupTarget.WEBDAV -> webDav
    }

    private fun sources(): BackupSourceRegistry {
        val tempDir = File(apApp.cacheDir, "backup-restore").apply { mkdirs() }
        return BackupSourceRegistry(
            listOf(
                ModuleBackupSource(moduleAccess, tempDir),
                AllowlistBackupSource(PackageConfigAllowlistAccess()),
                PartitionBackupSource(partitionAccess, BackupConfig.partitions.toList(), tempDir),
            ),
        )
    }

    private fun List<RemoteEntry>.toItems(target: BackupTarget): List<BackupListItem> =
        mapNotNull { remote ->
            val entry = BackupPaths.parse(
                relativePath = remote.relativePath,
                sizeBytes = remote.sizeBytes,
                sha256 = remote.sha256.orEmpty(),
                createdAtEpochMs = remote.lastModifiedEpochMs ?: 0L,
            ) ?: return@mapNotNull null
            BackupListItem(
                entry = entry,
                target = target,
                sizeBytes = remote.sizeBytes,
            )
        }
}
