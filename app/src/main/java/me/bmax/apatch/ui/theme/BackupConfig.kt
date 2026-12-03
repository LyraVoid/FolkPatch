package me.bmax.apatch.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import me.bmax.apatch.APApplication

private val DefaultPartitions = setOf("boot", "init_boot", "vendor_boot")

object BackupConfig {
    private const val PREF_KEY_BACKUP_ENABLED = "backup_enabled"
    private const val PREF_KEY_WEBDAV_URL = "webdav_url"
    private const val PREF_KEY_WEBDAV_USERNAME = "webdav_username"
    private const val PREF_KEY_WEBDAV_PATH = "webdav_path"
    private const val PREF_KEY_LOCAL_ENABLED = "backup_local_enabled"
    private const val PREF_KEY_ALLOWLIST_ENABLED = "backup_allowlist_enabled"
    private const val PREF_KEY_PARTITIONS = "backup_partitions"
    private const val PREF_KEY_BACKUP_BEFORE_FLASH = "backup_before_flash"
    private const val PREF_KEY_MODULES_ENABLED = "backup_modules_enabled"

    private val prefs get() = APApplication.sharedPreferences

    private var backupEnabledState by mutableStateOf(prefs.getBoolean(PREF_KEY_BACKUP_ENABLED, false))
    private var webdavUrlState by mutableStateOf(prefs.getString(PREF_KEY_WEBDAV_URL, "").orEmpty())
    private var webdavUsernameState by mutableStateOf(prefs.getString(PREF_KEY_WEBDAV_USERNAME, "").orEmpty())
    private var webdavPathState by mutableStateOf(prefs.getString(PREF_KEY_WEBDAV_PATH, "/") ?: "/")
    private var localEnabledState by mutableStateOf(prefs.getBoolean(PREF_KEY_LOCAL_ENABLED, true))
    private var allowlistEnabledState by mutableStateOf(prefs.getBoolean(PREF_KEY_ALLOWLIST_ENABLED, true))
    private var modulesEnabledState by mutableStateOf(prefs.getBoolean(PREF_KEY_MODULES_ENABLED, true))
    private var backupBeforeFlashState by mutableStateOf(prefs.getBoolean(PREF_KEY_BACKUP_BEFORE_FLASH, false))
    private var partitionsState by mutableStateOf(
        prefs.getStringSet(PREF_KEY_PARTITIONS, null) ?: DefaultPartitions,
    )

    var isBackupEnabled: Boolean
        get() = backupEnabledState
        set(value) {
            backupEnabledState = value
            prefs.edit().putBoolean(PREF_KEY_BACKUP_ENABLED, value).apply()
        }

    var webdavUrl: String
        get() = webdavUrlState
        set(value) {
            webdavUrlState = value
            prefs.edit().putString(PREF_KEY_WEBDAV_URL, value).apply()
        }

    var webdavUsername: String
        get() = webdavUsernameState
        set(value) {
            webdavUsernameState = value
            prefs.edit().putString(PREF_KEY_WEBDAV_USERNAME, value).apply()
        }

    var webdavPath: String
        get() = webdavPathState
        set(value) {
            webdavPathState = value
            prefs.edit().putString(PREF_KEY_WEBDAV_PATH, value).apply()
        }

    var localEnabled: Boolean
        get() = localEnabledState
        set(value) {
            localEnabledState = value
            prefs.edit().putBoolean(PREF_KEY_LOCAL_ENABLED, value).apply()
        }

    var allowlistEnabled: Boolean
        get() = allowlistEnabledState
        set(value) {
            allowlistEnabledState = value
            prefs.edit().putBoolean(PREF_KEY_ALLOWLIST_ENABLED, value).apply()
        }

    var modulesEnabled: Boolean
        get() = modulesEnabledState
        set(value) {
            modulesEnabledState = value
            prefs.edit().putBoolean(PREF_KEY_MODULES_ENABLED, value).apply()
        }

    var partitions: Set<String>
        get() = partitionsState
        set(value) {
            partitionsState = value
            prefs.edit().putStringSet(PREF_KEY_PARTITIONS, value).apply()
        }

    var backupBeforeFlash: Boolean
        get() = backupBeforeFlashState
        set(value) {
            backupBeforeFlashState = value
            prefs.edit().putBoolean(PREF_KEY_BACKUP_BEFORE_FLASH, value).apply()
        }
}
