package me.bmax.apatch.data.backup.source

import java.io.File
import me.bmax.apatch.data.backup.BackupArtifact
import me.bmax.apatch.data.backup.BackupContent
import me.bmax.apatch.data.backup.BackupEntry
import me.bmax.apatch.data.backup.BackupKind
import me.bmax.apatch.data.backup.BackupOrigin
import me.bmax.apatch.data.backup.BackupSource
import me.bmax.apatch.data.backup.MODULE_MARKER_INSTALLER
import me.bmax.apatch.data.backup.MODULE_MARKER_SNAPSHOT
import me.bmax.apatch.data.backup.ModuleBackupMeta
import me.bmax.apatch.data.backup.backupIsoTimestamp
import me.bmax.apatch.data.backup.backupResult
import me.bmax.apatch.data.backup.moduleArchiveName
import me.bmax.apatch.data.backup.moduleMetaFileName
import me.bmax.apatch.data.backup.sanitizeSegment
import me.bmax.apatch.data.backup.sha256

data class InstalledModule(
    val id: String,
    val name: String,
    val versionName: String,
    val versionCode: Int,
    val author: String,
    val metamodule: Boolean,
)

data class ModuleInstaller(
    val file: File,
    val originalName: String = file.name,
)

interface ModuleAccess {

    suspend fun installedModules(): Result<List<InstalledModule>>

    suspend fun inspectInstaller(zip: File): Result<InstalledModule>

    suspend fun packModule(moduleId: String, target: File): Result<Unit>

    suspend fun installModule(zip: File): Result<Unit>
}

class ModuleBackupSource(
    private val access: ModuleAccess,
    private val tempDir: File,
    private val installers: List<ModuleInstaller> = emptyList(),
    private val clock: () -> Long = System::currentTimeMillis,
) : BackupSource {

    override val kind: BackupKind = BackupKind.MODULE

    override suspend fun list(): Result<List<BackupEntry>> = access.installedModules().map { modules ->
        modules.map { module ->
            BackupEntry(
                id = module.id,
                kind = kind,
                moduleId = module.id,
                displayName = module.name.ifBlank { module.id },
                versionName = module.versionName,
                versionCode = module.versionCode,
                source = BackupOrigin.SNAPSHOT,
            )
        }
    }

    override suspend fun export(): Result<List<BackupArtifact>> = backupResult {
        val createdAt = backupIsoTimestamp(clock())
        val created = mutableListOf<File>()
        try {
            val artifacts = mutableListOf<BackupArtifact>()
            val installerIds = mutableSetOf<String>()
            for (installer in installers) {
                val module = access.inspectInstaller(installer.file).getOrThrow()
                installerIds += module.id
                artifacts += installerArtifact(module, installer, createdAt)
            }
            // Snapshot the installed copy as well: the installer alone cannot restore the current state.
            // Without installers (manual backup) every installed module is snapshotted.
            val installed = access.installedModules().getOrThrow()
            val snapshots = if (installers.isEmpty()) installed else installed.filter { it.id in installerIds }
            for (module in snapshots) {
                val target = File(tempDir, "module-${sanitizeSegment(module.id)}.zip")
                created += target
                access.packModule(module.id, target).getOrThrow()
                artifacts += snapshotArtifact(module, target, createdAt)
            }
            artifacts
        } catch (e: Throwable) {
            created.forEach { it.delete() }
            throw e
        }
    }

    override suspend fun restore(entry: BackupEntry, content: BackupContent): Result<Unit> = backupResult {
        val temp = File.createTempFile("restore-", ".zip", tempDir)
        try {
            content.open().use { input -> temp.outputStream().use { input.copyTo(it) } }
            access.installModule(temp).getOrThrow()
        } finally {
            temp.delete()
        }
    }

    override suspend fun delete(entry: BackupEntry): Result<Unit> = Result.success(Unit)

    private suspend fun installerArtifact(
        module: InstalledModule,
        installer: ModuleInstaller,
        createdAt: String,
    ): BackupArtifact {
        val sha256 = installer.file.sha256()
        val fileName = moduleArchiveName(
            moduleId = module.id,
            versionName = module.versionName,
            versionCode = module.versionCode,
            epochMs = clock(),
            marker = MODULE_MARKER_INSTALLER,
        )
        return BackupArtifact(
            kind = kind,
            moduleId = module.id,
            fileName = fileName,
            metaFileName = moduleMetaFileName(fileName),
            sha256 = sha256,
            metaJson = meta(
                module = module,
                originalFileName = installer.originalName,
                sizeBytes = installer.file.length(),
                sha256 = sha256,
                source = BackupOrigin.ARCHIVED_INSTALLER,
                createdAt = createdAt,
            ).toJson(),
            file = installer.file,
        )
    }

    private suspend fun snapshotArtifact(
        module: InstalledModule,
        target: File,
        createdAt: String,
    ): BackupArtifact {
        val sha256 = target.sha256()
        val fileName = moduleArchiveName(
            moduleId = module.id,
            versionName = module.versionName,
            versionCode = module.versionCode,
            epochMs = clock(),
            marker = MODULE_MARKER_SNAPSHOT,
        )
        return BackupArtifact(
            kind = kind,
            moduleId = module.id,
            fileName = fileName,
            metaFileName = moduleMetaFileName(fileName),
            sha256 = sha256,
            metaJson = meta(
                module = module,
                originalFileName = fileName,
                sizeBytes = target.length(),
                sha256 = sha256,
                source = BackupOrigin.SNAPSHOT,
                createdAt = createdAt,
            ).toJson(),
            file = target,
        )
    }

    private fun meta(
        module: InstalledModule,
        originalFileName: String,
        sizeBytes: Long,
        sha256: String,
        source: BackupOrigin,
        createdAt: String,
    ): ModuleBackupMeta = ModuleBackupMeta(
        moduleId = module.id,
        name = module.name,
        versionName = module.versionName,
        versionCode = module.versionCode,
        author = module.author,
        metamodule = module.metamodule,
        originalFileName = originalFileName,
        sizeBytes = sizeBytes,
        sha256 = sha256,
        source = source,
        createdAt = createdAt,
    )
}
