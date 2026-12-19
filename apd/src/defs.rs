use const_format::concatcp;

pub const ADB_DIR: &str = "/data/adb/";
pub const WORKING_DIR: &str = concatcp!(ADB_DIR, "ap/");
pub const CONFIG_FILE: &str = concatcp!(WORKING_DIR, "config");
pub const LEGACY_SELINUX_HIDE_FILE: &str = concatcp!(WORKING_DIR, "selinux_hide");
pub const LEGACY_GLOBAL_NAMESPACE_FILE: &str = concatcp!(ADB_DIR, ".global_namespace_enable");
pub const BINARY_DIR: &str = concatcp!(WORKING_DIR, "bin/");
pub const APATCH_LOG_FOLDER: &str = concatcp!(WORKING_DIR, "log/");

pub const AP_RC_PATH: &str = concatcp!(WORKING_DIR, ".aprc");
pub const MAGIC_MOUNT_FILE: &str = concatcp!(ADB_DIR, ".magic_mount_enable");
pub const FOLK_MOUNT_CONFIG: &str = concatcp!(WORKING_DIR, "folk_mount_mode");
pub const FOLK_MOUNT_RUNTIME: &str = concatcp!(WORKING_DIR, "folk_mount_runtime.json");
pub const HIDE_SERVICE_FILE: &str = concatcp!(WORKING_DIR, "hide_service");
pub const RETIRED_FPD_PATH: &str = concatcp!(BINARY_DIR, "fpd");
pub const UMOUNT_SERVICE_FILE: &str = concatcp!(WORKING_DIR, "umount_service");
pub const UMOUNT_PATH_FILE: &str = concatcp!(WORKING_DIR, "UmountPATH");
pub const UMOUNT_RESULT_FILE: &str = "/dev/.folkpatch_mount_cleanup";
pub const UTS_SPOOF_ENABLE_FILE: &str = concatcp!(WORKING_DIR, "uts_enable");
pub const UTS_SPOOF_CONFIG_FILE: &str = concatcp!(WORKING_DIR, "uts_config");
pub const UTS_SPOOF_BOOT_PENDING: &str = concatcp!(WORKING_DIR, "uts_pending");
pub const UTS_SPOOF_RETRY_FILE: &str = concatcp!(WORKING_DIR, "uts_retry");
pub const DAEMON_PATH: &str = concatcp!(ADB_DIR, "apd");
pub const MANAGER_PACKAGE_FILE: &str = concatcp!(WORKING_DIR, "manager_package");

// Built-in FolkZygisk engine, runtime and boot-protection state. The engine
// itself lives under BINARY_DIR so it shares the existing root-owned tree.
pub const ZYGISK_CONFIG_FILE: &str = concatcp!(WORKING_DIR, "zygisk.json");
pub const ZYGISK_LOCK_FILE: &str = concatcp!(WORKING_DIR, "zygisk.lock");
pub const ZYGISK_ENGINE_DIR: &str = concatcp!(BINARY_DIR, "folkzygisk");
pub const ZYGISK_RUNTIME_DIR: &str = concatcp!(WORKING_DIR, ".zygisk");
pub const ZYGISK_STATE_FILE: &str = concatcp!(ZYGISK_RUNTIME_DIR, "/state.json");
pub const ZYGISK_BOOT_GUARD_FILE: &str = concatcp!(WORKING_DIR, "zygisk-boot.json");
pub const STARTUP_EPOCH_FILE: &str = concatcp!(WORKING_DIR, "startup_epoch.json");
pub const STARTUP_EPOCH_LOCK: &str = concatcp!(WORKING_DIR, "startup_epoch.lock");

// Built-in Sui extension: the payload is a normal module under MODULE_DIR, while
// apd owns its enable state, manager identity and daemon supervision.
pub const SUI_MODULE_ID: &str = "folk-sui";
pub const SUI_MODULE_DIR: &str = concatcp!(MODULE_DIR, "folk-sui");
pub const SUI_STATE_DIR: &str = concatcp!(WORKING_DIR, "sui/");
pub const SUI_STATE_FILE: &str = concatcp!(SUI_STATE_DIR, "state.json");
pub const SUI_BOOT_MARKER: &str = concatcp!(SUI_STATE_DIR, "boot");
pub const SUI_DAEMON_LOG: &str = concatcp!(SUI_STATE_DIR, "daemon.log");
pub const SUI_WATCHDOG_LOCK: &str = concatcp!(SUI_STATE_DIR, "watchdog.lock");
pub const SUI_MANAGER_IDENTITY: &str = concatcp!(SUI_STATE_DIR, "manager.json");
pub const SUI_LOCK_FILE: &str = concatcp!(WORKING_DIR, "sui.lock");

pub const PATHHIDE_DIR: &str = concatcp!(WORKING_DIR, "pathhide/");
pub const PATHHIDE_ENABLE_FILE: &str = concatcp!(PATHHIDE_DIR, "enabled");
pub const PATHHIDE_PATHS_FILE: &str = concatcp!(PATHHIDE_DIR, "paths");
pub const PATHHIDE_UIDS_FILE: &str = concatcp!(PATHHIDE_DIR, "uids");
pub const PATHHIDE_UID_MODE_FILE: &str = concatcp!(PATHHIDE_DIR, "uid_mode");
pub const PATHHIDE_FILTER_SYSTEM_FILE: &str = concatcp!(PATHHIDE_DIR, "filter_system");
pub const PATHHIDE_RETRY_FILE: &str = concatcp!(PATHHIDE_DIR, "retry");

pub const NETISOLATE_DIR: &str = concatcp!(WORKING_DIR, "netisolate/");
pub const NETISOLATE_ENABLE_FILE: &str = concatcp!(NETISOLATE_DIR, "enabled");
pub const NETISOLATE_UIDS_FILE: &str = concatcp!(NETISOLATE_DIR, "uids");

// Compatibility for files written by earlier FolkPatch builds.
pub const LEGACY_HIDE_SERVICE_FILE: &str = concatcp!(ADB_DIR, ".hide_service_enable");
pub const LEGACY_UMOUNT_SERVICE_FILE: &str = concatcp!(ADB_DIR, ".umount_service_enable");
pub const LEGACY_FPD_PATH: &str = concatcp!(ADB_DIR, "fp/bin/fpd");
pub const LEGACY_UMOUNT_PATH_FILE: &str = concatcp!(ADB_DIR, "fp/UmountPATH");
pub const LEGACY_UTS_SPOOF_ENABLE_FILE: &str = concatcp!(ADB_DIR, ".uts_spoof_enable");
pub const LEGACY_UTS_SPOOF_CONFIG_FILE: &str = concatcp!(ADB_DIR, ".uts_spoof_config");
pub const LEGACY_UTS_SPOOF_BOOT_PENDING: &str = concatcp!(ADB_DIR, ".uts_spoof_boot_pending");
pub const LEGACY_UTS_SPOOF_RETRY_FILE: &str = concatcp!(ADB_DIR, ".uts_spoof_retry");
pub const LEGACY_PATHHIDE_DIR: &str = concatcp!(ADB_DIR, "fp/pathhide/");
pub const LEGACY_PATHHIDE_ENABLE_FILE: &str = concatcp!(LEGACY_PATHHIDE_DIR, "enabled");
pub const LEGACY_PATHHIDE_PATHS_FILE: &str = concatcp!(LEGACY_PATHHIDE_DIR, "paths");
pub const LEGACY_PATHHIDE_UIDS_FILE: &str = concatcp!(LEGACY_PATHHIDE_DIR, "uids");
pub const LEGACY_PATHHIDE_UID_MODE_FILE: &str = concatcp!(LEGACY_PATHHIDE_DIR, "uid_mode");
pub const LEGACY_PATHHIDE_FILTER_SYSTEM_FILE: &str =
    concatcp!(LEGACY_PATHHIDE_DIR, "filter_system");
pub const LEGACY_PATHHIDE_RETRY_FILE: &str = concatcp!(LEGACY_PATHHIDE_DIR, "retry");
pub const LEGACY_NETISOLATE_DIR: &str = concatcp!(ADB_DIR, "fp/netisolate/");
pub const LEGACY_NETISOLATE_ENABLE_FILE: &str = concatcp!(LEGACY_NETISOLATE_DIR, "enabled");
pub const LEGACY_NETISOLATE_UIDS_FILE: &str = concatcp!(LEGACY_NETISOLATE_DIR, "uids");

pub const MODULE_DIR: &str = concatcp!(ADB_DIR, "modules/");
pub const PLUGIN_DIR: &str = concatcp!(ADB_DIR, "plugins/");
pub const PLUGIN_STAGE_DIR: &str = concatcp!(ADB_DIR, "plugins_stage/");
pub const AP_OVERLAY_SOURCE: &str = "APatch";

// warning: this directory should not change, or you need to change the code in module_installer.sh!!!
pub const MODULE_UPDATE_DIR: &str = concatcp!(ADB_DIR, "modules_update/");

pub const TEMP_DIR: &str = "/debug_ramdisk";
pub const TEMP_DIR_LEGACY: &str = "/sbin";

pub const MODULE_WEB_DIR: &str = "webroot";
pub const MODULE_ACTION_SH: &str = "action.sh";
pub const DISABLE_FILE_NAME: &str = "disable";
pub const SKIP_MOUNT_FILE_NAME: &str = "skip_mount";
pub const UPDATE_FILE_NAME: &str = "update";
pub const REMOVE_FILE_NAME: &str = "remove";

// Metamodule support
pub const METAMODULE_MOUNT_SCRIPT: &str = "metamount.sh";
pub const METAMODULE_METAINSTALL_SCRIPT: &str = "metainstall.sh";
pub const METAMODULE_METAUNINSTALL_SCRIPT: &str = "metauninstall.sh";
pub const METAMODULE_DIR: &str = concatcp!(ADB_DIR, "metamodule/");

// Module config
pub const MODULE_CONFIG_DIR: &str = concatcp!(WORKING_DIR, "module_configs/");
pub const PERSIST_CONFIG_NAME: &str = "persist.config";
pub const TEMP_CONFIG_NAME: &str = "tmp.config";

pub const PTS_NAME: &str = "pts";

pub const VERSION_CODE: &str = include_str!(concat!(env!("OUT_DIR"), "/VERSION_CODE"));
pub const VERSION_NAME: &str = include_str!(concat!(env!("OUT_DIR"), "/VERSION_NAME"));
