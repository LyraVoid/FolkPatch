package me.bmax.apatch.ui.viewmodel

import android.util.Log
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
import me.bmax.apatch.data.backup.BackupPlan
import me.bmax.apatch.data.backup.BackupSource
import me.bmax.apatch.data.backup.BackupSourceRegistry
import me.bmax.apatch.data.backup.BackupStorage
import me.bmax.apatch.data.backup.WEBDAV_PASSWORD_SECRET_KEY
import me.bmax.apatch.data.backup.backupResult
import me.bmax.apatch.data.backup.device.KeystoreSecretStore
import me.bmax.apatch.data.backup.device.PackageConfigAllowlistAccess
import me.bmax.apatch.data.backup.device.RootModuleAccess
import me.bmax.apatch.data.backup.device.RootPartitionAccess
import me.bmax.apatch.data.backup.local.LocalBackupStorage
import me.bmax.apatch.data.backup.source.AllowlistBackupSource
import me.bmax.apatch.data.backup.source.ModuleBackupSource
import me.bmax.apatch.data.backup.source.PartitionBackupSource
import me.bmax.apatch.data.backup.source.collectKnownStockSha1
import me.bmax.apatch.data.backup.webDavBackupStorage
import me.bmax.apatch.data.backup.webdav.WebDavBackupStorage
import me.bmax.apatch.ui.theme.BackupConfig

data class BackupOutcome(
    val written: Int,
    val skipped: Int,
    val failed: Int,
)

enum class WebDavTestState { IDLE, RUNNING, SUCCESS, FAILED }

data class BackupUiState(
    val localEnabled: Boolean = true,
    val webDavEnabled: Boolean = false,
    val webDavUrl: String = "",
    val webDavUsername: String = "",
    val webDavPasswordSet: Boolean = false,
    val webDavPath: String = "",
    val modulesEnabled: Boolean = true,
    val allowlistEnabled: Boolean = true,
    val selectedPartitions: Set<String> = emptySet(),
    val availablePartitions: List<String> = emptyList(),
    val partitionsLoaded: Boolean = false,
    val backupBeforeFlash: Boolean = false,
    val busy: Boolean = false,
    val testState: WebDavTestState = WebDavTestState.IDLE,
    val outcome: BackupOutcome? = null,
    val error: String? = null,
) {
    val canBackup: Boolean get() = (localEnabled || webDavEnabled) &&
        (modulesEnabled || allowlistEnabled || selectedPartitions.isNotEmpty())
}

class BackupViewModel(
    private val secrets: KeystoreSecretStore = KeystoreSecretStore(apApp),
    private val partitionAccess: RootPartitionAccess = RootPartitionAccess(),
) : ViewModel() {

    private val mutable = MutableStateFlow(
        BackupUiState(
            localEnabled = BackupConfig.localEnabled,
            webDavEnabled = BackupConfig.isBackupEnabled,
            webDavUrl = BackupConfig.webdavUrl,
            webDavUsername = BackupConfig.webdavUsername,
            webDavPasswordSet = secrets.has(WEBDAV_PASSWORD_SECRET_KEY),
            webDavPath = BackupConfig.webdavPath,
            modulesEnabled = BackupConfig.modulesEnabled,
            allowlistEnabled = BackupConfig.allowlistEnabled,
            selectedPartitions = BackupConfig.partitions,
            backupBeforeFlash = BackupConfig.backupBeforeFlash,
        )
    )
    val state = mutable.asStateFlow()

    init {
        refreshPartitions()
    }

    private fun refreshPartitions() {
        viewModelScope.launch {
            val partitions = withContext(Dispatchers.IO) {
                partitionAccess.availablePartitions().getOrDefault(emptyList())
            }
            mutable.update { it.copy(availablePartitions = partitions, partitionsLoaded = true) }
        }
    }

    fun setLocalEnabled(value: Boolean) {
        BackupConfig.localEnabled = value
        mutable.update { it.copy(localEnabled = value) }
    }

    fun setWebDavEnabled(value: Boolean) {
        BackupConfig.isBackupEnabled = value
        mutable.update { it.copy(webDavEnabled = value) }
    }

    fun setWebDavUrl(value: String) {
        BackupConfig.webdavUrl = value
        mutable.update { it.copy(webDavUrl = value) }
    }

    fun setWebDavUsername(value: String) {
        BackupConfig.webdavUsername = value
        mutable.update { it.copy(webDavUsername = value) }
    }

    fun setWebDavPath(value: String) {
        BackupConfig.webdavPath = value
        mutable.update { it.copy(webDavPath = value) }
    }

    fun setWebDavPassword(value: String) {
        if (value.isBlank()) {
            secrets.remove(WEBDAV_PASSWORD_SECRET_KEY)
        } else {
            secrets.put(WEBDAV_PASSWORD_SECRET_KEY, value)
        }
        mutable.update { it.copy(webDavPasswordSet = secrets.has(WEBDAV_PASSWORD_SECRET_KEY)) }
    }

    fun setModulesEnabled(value: Boolean) {
        BackupConfig.modulesEnabled = value
        mutable.update { it.copy(modulesEnabled = value) }
    }

    fun setAllowlistEnabled(value: Boolean) {
        BackupConfig.allowlistEnabled = value
        mutable.update { it.copy(allowlistEnabled = value) }
    }

    fun setPartitionEnabled(partition: String, enabled: Boolean) {
        val updated = mutable.value.selectedPartitions.toMutableSet().apply {
            if (enabled) add(partition) else remove(partition)
        }
        BackupConfig.partitions = updated
        mutable.update { it.copy(selectedPartitions = updated) }
    }

    fun setBackupBeforeFlash(value: Boolean) {
        BackupConfig.backupBeforeFlash = value
        mutable.update { it.copy(backupBeforeFlash = value) }
    }

    fun clearOutcome() {
        mutable.update { it.copy(outcome = null) }
    }

    fun clearError() {
        mutable.update { it.copy(error = null) }
    }

    fun clearTestResult() {
        mutable.update { it.copy(testState = WebDavTestState.IDLE) }
    }

    fun testWebDav() {
        val snapshot = mutable.value
        if (snapshot.testState == WebDavTestState.RUNNING) return
        mutable.update { it.copy(testState = WebDavTestState.RUNNING, error = null) }
        viewModelScope.launch {
            val succeeded = withContext(Dispatchers.IO) {
                backupResult {
                    webDavStorageOrNull(snapshot)?.test()?.getOrThrow()
                        ?: throw IllegalArgumentException("WebDAV URL is empty")
                }.isSuccess
            }
            mutable.update {
                it.copy(testState = if (succeeded) WebDavTestState.SUCCESS else WebDavTestState.FAILED)
            }
        }
    }

    fun backupNow() {
        val snapshot = mutable.value
        if (snapshot.busy || !snapshot.canBackup) return
        mutable.update { it.copy(busy = true, outcome = null, error = null) }
        viewModelScope.launch {
            try {
                val storages = buildStorages(snapshot)
                check(storages.isNotEmpty()) { "No backup destination configured" }
                val tempDir = File(apApp.cacheDir, "backup").apply { mkdirs() }
                val knownStockSha1 = withContext(Dispatchers.IO) { collectKnownStockSha1(storages) }
                val sources = buildSources(snapshot, tempDir, knownStockSha1)
                check(sources.kinds.isNotEmpty()) { "No backup source available" }
                val engine = BackupEngine(sources, storages)
                val outcome = withContext(Dispatchers.IO) {
                    val plan = BackupPlan(
                        localEnabled = snapshot.localEnabled,
                        webDavEnabled = snapshot.webDavEnabled,
                        modules = snapshot.modulesEnabled,
                        allowlist = snapshot.allowlistEnabled,
                        partitions = snapshot.selectedPartitions,
                    )
                    var written = 0
                    var skipped = 0
                    var failed = 0
                    for (kind in plan.kinds) {
                        if (sources.sourceFor(kind) == null) continue
                        val result = engine.backup(kind)
                        result.failures.forEach { failure ->
                            Log.w(
                                TAG,
                                "backup $kind ${failure.operation} failed at ${failure.path} (${failure.storage})",
                                failure.cause,
                            )
                        }
                        written += result.written.size
                        skipped += result.skipped.size
                        failed += result.failures.size
                    }
                    BackupOutcome(written = written, skipped = skipped, failed = failed)
                }
                mutable.update { it.copy(busy = false, outcome = outcome) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "backup run failed", e)
                mutable.update { it.copy(busy = false, error = e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    private fun buildStorages(state: BackupUiState): List<BackupStorage> = buildList {
        if (state.localEnabled) add(LocalBackupStorage(apApp))
        if (state.webDavEnabled) {
            webDavStorageOrNull(state)?.let { add(it) }
        }
    }

    private fun buildSources(
        state: BackupUiState,
        tempDir: File,
        knownStockSha1: Set<String>,
    ): BackupSourceRegistry {
        val sources = mutableListOf<BackupSource>()
        if (state.modulesEnabled) sources += ModuleBackupSource(RootModuleAccess(), tempDir)
        if (state.allowlistEnabled) sources += AllowlistBackupSource(PackageConfigAllowlistAccess())
        val partitions = state.availablePartitions.filter { it in state.selectedPartitions }
        if (partitions.isNotEmpty()) {
            sources += PartitionBackupSource(
                access = partitionAccess,
                partitions = partitions,
                tempDir = tempDir,
                knownStockSha1 = knownStockSha1,
            )
        }
        return BackupSourceRegistry(sources)
    }

    private fun webDavStorageOrNull(state: BackupUiState): WebDavBackupStorage? = webDavBackupStorage(
        secrets, state.webDavUrl, state.webDavUsername, state.webDavPath,
    )

    private companion object {
        const val TAG = "FolkPatchBackup"
    }
}
