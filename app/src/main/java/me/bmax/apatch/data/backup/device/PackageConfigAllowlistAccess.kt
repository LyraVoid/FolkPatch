package me.bmax.apatch.data.backup.device

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.bmax.apatch.Natives
import me.bmax.apatch.data.backup.AllowlistDocument
import me.bmax.apatch.data.backup.backupIsoTimestamp
import me.bmax.apatch.data.backup.backupResult
import me.bmax.apatch.data.backup.source.AllowlistAccess
import me.bmax.apatch.data.backup.toConfig
import me.bmax.apatch.data.backup.toDto
import me.bmax.apatch.util.PkgConfig

class PackageConfigAllowlistAccess : AllowlistAccess {

    override suspend fun exportDocument(): Result<AllowlistDocument> = withContext(Dispatchers.IO) {
        backupResult {
            // /data/adb is root-only: as the app user the file reads back empty instead of failing.
            Natives.su()
            val configs = PkgConfig.readConfigs()
            AllowlistDocument(
                exportedAt = backupIsoTimestamp(System.currentTimeMillis()),
                appVersion = "",
                entries = configs.values.map { it.toDto() }.sortedBy { it.packageName },
            )
        }
    }

    override suspend fun applyDocument(document: AllowlistDocument): Result<Unit> =
        withContext(Dispatchers.IO) {
            backupResult {
                Natives.su()
                PkgConfig.updateConfigs(document.entries.map { it.toConfig() })
            }
        }
}
