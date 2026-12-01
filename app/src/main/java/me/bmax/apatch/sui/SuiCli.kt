package me.bmax.apatch.sui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.util.rootShellForResult
import org.json.JSONObject

/** Blocking access to the apd Sui surface. Call from a background dispatcher. */
object SuiCli {
    fun status(): SuiStatus =
        SuiStatus.fromJson(JSONObject(run("status --json")))

    fun setEnabled(enabled: Boolean) {
        run(if (enabled) "enable" else "disable")
    }

    fun repair() {
        run("repair")
    }

    private fun run(arguments: String): String {
        val result = rootShellForResult("${APApplication.APD_PATH} sui $arguments")
        check(result.isSuccess) {
            result.err.joinToString("\n").ifBlank { "apd: ${result.code}" }
        }
        return result.out.joinToString("\n")
    }
}

/** Read and write Sui's own permission model through the bridge Sui trusts. */
object SuiRepository {
    suspend fun status(): Result<SuiStatus> = withContext(Dispatchers.IO) {
        runCatching { SuiCli.status() }
    }

    suspend fun setEnabled(enabled: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { SuiCli.setEnabled(enabled) }
    }

    suspend fun repair(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { SuiCli.repair() }
    }

    suspend fun probeManagement(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val service = SuiBridge.service() ?: error("sui_bridge_unavailable")
            val uid = android.os.Process.myUid()
            val flags = service.getFlagsForUid(uid, SuiBridge.MASK_PERMISSION)
            // Idempotent write: it throws unless Sui accepts this app as its manager.
            service.updateFlagsForUid(uid, SuiBridge.MASK_PERMISSION, flags)
            "binder=ok uid=$uid flags=$flags"
        }
    }

    suspend fun appPermissions(): Result<List<SuiApp>> = withContext(Dispatchers.IO) {
        runCatching {
            val service = SuiBridge.service() ?: error("sui_bridge_unavailable")
            val pm = me.bmax.apatch.apApp.packageManager
            val entries = LinkedHashMap<Int, SuiApp>()
            val launcher = android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
            for (resolved in pm.queryIntentActivities(launcher, 0)) {
                val info = resolved.activityInfo?.applicationInfo ?: continue
                val uid = info.uid
                // Root, shell and system uids are not app permission targets.
                if (uid < 10000 || entries.containsKey(uid)) {
                    continue
                }
                val packageInfo = runCatching {
                    pm.getPackageInfo(info.packageName, android.content.pm.PackageManager.GET_PERMISSIONS)
                }.getOrNull()
                entries[uid] = SuiApp(
                    uid = uid,
                    packageName = info.packageName,
                    label = pm.getApplicationLabel(info).toString(),
                    mode = service.getFlagsForUid(uid, SuiApp.MODE_MASK),
                    applicationInfo = info,
                    packageInfo = packageInfo,
                    requestsShizuku = packageInfo?.requestedPermissions
                        ?.contains(SuiApp.PERMISSION_API_V23) == true,
                )
            }
            entries.values.sortedBy { it.label.lowercase() }
        }
    }

    suspend fun setAppMode(uid: Int, mode: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val service = SuiBridge.service() ?: error("sui_bridge_unavailable")
            service.updateFlagsForUid(uid, SuiApp.MODE_MASK, mode)
        }
    }

    suspend fun launchableAppCount(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val launcher = android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
            me.bmax.apatch.apApp.packageManager.queryIntentActivities(launcher, 0)
                .mapNotNull { it.activityInfo?.applicationInfo?.uid }
                .filter { it >= 10000 }
                .distinct()
                .size
        }
    }

    suspend fun defaultMode(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            SuiBridge.defaultMode() ?: error("sui_no_default_permission")
        }
    }

    suspend fun setDefaultMode(mode: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            check(SuiBridge.setDefaultMode(mode and SuiApp.MODE_MASK)) {
                "Sui rejected the default permission"
            }
        }
    }

    suspend fun settingsFlags(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            SuiBridge.globalSettings() ?: error("sui_no_global_settings")
        }
    }

    suspend fun setSettingsFlags(flags: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            check(SuiBridge.setGlobalSettings(flags)) { "sui_setting_rejected" }
        }
    }

    suspend fun hiddenUids(): Result<List<Int>> = withContext(Dispatchers.IO) {
        runCatching {
            SuiBridge.hiddenUids()?.toList() ?: error("sui_no_hidden_apps")
        }
    }
}
