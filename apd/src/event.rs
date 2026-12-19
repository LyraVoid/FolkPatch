use crate::sepolicy::{apply_folkpatch_extra_rules, get_policy_main};
use anyhow::{Context, Result};
use libc::SIGPWR;
use log::{info, warn};
use notify::{
    Config, Event, EventKind, INotifyWatcher, RecursiveMode, Watcher,
    event::{ModifyKind, RenameMode},
};
use signal_hook::{consts::signal::*, iterator::Signals};
use std::process::Stdio;
use std::{
    env, fs,
    os::unix::{fs::PermissionsExt, process::CommandExt},
    path::{Path, PathBuf},
    process::Command,
    sync::{Arc, Mutex},
    thread,
    time::Duration,
};

use crate::{
    assets, defs, lua, metamodule, module, restorecon, supercall,
    supercall::{init_load_su_path, refresh_ap_package_list},
    utils::{self, switch_cgroups},
};

fn migrate_file(old: &str, new: &str) -> Result<()> {
    let old_path = Path::new(old);
    if !old_path.exists() {
        return Ok(());
    }
    if let Some(parent) = Path::new(new).parent() {
        fs::create_dir_all(parent)?;
    }
    if !Path::new(new).exists() && fs::rename(old_path, new).is_err() {
        fs::copy(old_path, new)?;
    }
    if Path::new(new).exists() {
        let _ = fs::remove_file(old_path);
    }
    Ok(())
}

fn migrate_legacy_feature_paths() {
    let files = [
        (defs::LEGACY_HIDE_SERVICE_FILE, defs::HIDE_SERVICE_FILE),
        (defs::LEGACY_UMOUNT_SERVICE_FILE, defs::UMOUNT_SERVICE_FILE),
        (defs::LEGACY_UMOUNT_PATH_FILE, defs::UMOUNT_PATH_FILE),
        (
            defs::LEGACY_UTS_SPOOF_ENABLE_FILE,
            defs::UTS_SPOOF_ENABLE_FILE,
        ),
        (
            defs::LEGACY_UTS_SPOOF_CONFIG_FILE,
            defs::UTS_SPOOF_CONFIG_FILE,
        ),
        (
            defs::LEGACY_UTS_SPOOF_BOOT_PENDING,
            defs::UTS_SPOOF_BOOT_PENDING,
        ),
        (
            defs::LEGACY_UTS_SPOOF_RETRY_FILE,
            defs::UTS_SPOOF_RETRY_FILE,
        ),
        (
            defs::LEGACY_PATHHIDE_ENABLE_FILE,
            defs::PATHHIDE_ENABLE_FILE,
        ),
        (defs::LEGACY_PATHHIDE_PATHS_FILE, defs::PATHHIDE_PATHS_FILE),
        (defs::LEGACY_PATHHIDE_UIDS_FILE, defs::PATHHIDE_UIDS_FILE),
        (
            defs::LEGACY_PATHHIDE_UID_MODE_FILE,
            defs::PATHHIDE_UID_MODE_FILE,
        ),
        (
            defs::LEGACY_PATHHIDE_FILTER_SYSTEM_FILE,
            defs::PATHHIDE_FILTER_SYSTEM_FILE,
        ),
        (defs::LEGACY_PATHHIDE_RETRY_FILE, defs::PATHHIDE_RETRY_FILE),
        (
            defs::LEGACY_NETISOLATE_ENABLE_FILE,
            defs::NETISOLATE_ENABLE_FILE,
        ),
        (
            defs::LEGACY_NETISOLATE_UIDS_FILE,
            defs::NETISOLATE_UIDS_FILE,
        ),
    ];

    for (old, new) in files {
        if let Err(error) = migrate_file(old, new) {
            warn!("runtime configuration migration failed: {error}");
        }
    }
    let _ = fs::remove_dir(defs::LEGACY_PATHHIDE_DIR);
    let _ = fs::remove_dir(defs::LEGACY_NETISOLATE_DIR);
    for path in [defs::RETIRED_FPD_PATH, defs::LEGACY_FPD_PATH] {
        let _ = fs::remove_file(path);
    }
    let _ = fs::remove_dir("/data/adb/fp/bin");
    let _ = fs::remove_dir("/data/adb/fp");
}

fn add_config_value(content: &str, key: &str, value: &str) -> Option<String> {
    let has_key = content.lines().any(|line| {
        let line = line.trim();
        !line.starts_with('#')
            && line
                .split_once('=')
                .is_some_and(|(key_name, _)| key_name.trim() == key)
    });
    if has_key {
        return None;
    }
    let mut updated = content.to_string();
    if !updated.is_empty() && !updated.ends_with('\n') {
        updated.push('\n');
    }
    updated.push_str(&format!("{key}={value}\n"));
    Some(updated)
}

fn migrate_legacy_kernel_config() {
    let mut content = fs::read_to_string(defs::CONFIG_FILE).unwrap_or_default();
    let mut changed = false;
    if Path::new(defs::LEGACY_SELINUX_HIDE_FILE).exists()
        && let Some(updated) = add_config_value(&content, "selinux_mode", "selinux_hide")
    {
        content = updated;
        changed = true;
    }
    if let Ok(raw) = fs::read_to_string(defs::LEGACY_GLOBAL_NAMESPACE_FILE)
        && matches!(raw.trim(), "1" | "true")
        && let Some(updated) = add_config_value(&content, "global_namespace", "1")
    {
        content = updated;
        changed = true;
    }
    if changed {
        if let Some(parent) = Path::new(defs::CONFIG_FILE).parent()
            && let Err(error) = fs::create_dir_all(parent)
        {
            warn!("create kernel config directory failed: {error}");
            return;
        }
        if let Err(error) = fs::write(defs::CONFIG_FILE, content) {
            warn!("kernel config migration failed: {error}");
        }
    }
}

fn uts_is_active() -> bool {
    let Ok(raw) = fs::read_to_string(defs::UTS_SPOOF_CONFIG_FILE) else {
        return false;
    };
    let Ok(config) = serde_json::from_str::<serde_json::Value>(&raw) else {
        return false;
    };
    let release = config.get("release").and_then(|v| v.as_str()).unwrap_or("");
    let version = config.get("version").and_then(|v| v.as_str()).unwrap_or("");
    if release.is_empty() && version.is_empty() {
        return false;
    }
    let mut uts: libc::utsname = unsafe { std::mem::zeroed() };
    if unsafe { libc::uname(&mut uts) } != 0 {
        return false;
    }
    let current_release =
        unsafe { std::ffi::CStr::from_ptr(uts.release.as_ptr()) }.to_string_lossy();
    let current_version =
        unsafe { std::ffi::CStr::from_ptr(uts.version.as_ptr()) }.to_string_lossy();
    (release.is_empty() || current_release == release)
        && (version.is_empty() || current_version == version)
}

fn runtime_policy_unresolved(superkey: &Option<String>) -> usize {
    let mut unresolved = 0;

    if Path::new(defs::PATHHIDE_ENABLE_FILE).exists()
        && !supercall::pathhide_status(superkey).is_some_and(|(active, _)| active)
    {
        unresolved += 1;
    }
    if Path::new(defs::NETISOLATE_ENABLE_FILE).exists()
        && !supercall::netisolate_status(superkey).is_some_and(|(active, _)| active)
    {
        unresolved += 1;
    }
    if Path::new(defs::UTS_SPOOF_ENABLE_FILE).exists() && !uts_is_active() {
        unresolved += 1;
    }
    if crate::boot_hide::configured() && !crate::boot_hide::active() {
        unresolved += 1;
    }
    if crate::mount_cleanup::configured()
        && crate::mount_cleanup::last_result().is_some_and(|result| !result.is_empty())
    {
        unresolved += 1;
    }
    unresolved
}

pub fn runtime_policy_status(superkey: &Option<String>) -> serde_json::Value {
    let pathhide = supercall::pathhide_status(superkey);
    let netisolate = supercall::netisolate_status(superkey);
    let audit_count = supercall::su_audit_count(superkey);
    serde_json::json!({
        "superuser_stats": {
            "ready": audit_count.is_some(),
            "entries": audit_count,
        },
        "pathhide": {
            "configured": Path::new(defs::PATHHIDE_ENABLE_FILE).exists(),
            "active": pathhide.map(|v| v.0),
            "entries": pathhide.map(|v| v.1),
        },
        "netisolate": {
            "configured": Path::new(defs::NETISOLATE_ENABLE_FILE).exists(),
            "active": netisolate.map(|v| v.0),
            "entries": netisolate.map(|v| v.1),
        },
        "kernel_spoof": {
            "configured": Path::new(defs::UTS_SPOOF_ENABLE_FILE).exists(),
            "active": uts_is_active(),
        },
        "hide": {
            "configured": crate::boot_hide::configured(),
            "active": crate::boot_hide::active(),
        },
        "umount": {
            "configured": crate::mount_cleanup::configured(),
            "paths": Path::new(defs::UMOUNT_PATH_FILE).exists(),
            "last_error": crate::mount_cleanup::last_result(),
        },
        "unresolved": runtime_policy_unresolved(superkey),
    })
}

pub fn report_kernel(superkey: Option<String>, event: &str, state: &str) {
    let args = [
        superkey.unwrap_or("su".to_string()),
        "event".to_string(),
        event.to_string(),
        state.to_string(),
    ];
    let args_ref: Vec<&str> = args.iter().map(|s| s.as_str()).collect();
    // Best-effort notification to the kernel; a failed report must not abort
    // boot stages such as post-fs-data.
    if let Err(e) = utils::run_command("truncate", &args_ref, None)
        .and_then(|mut child| child.wait().map_err(anyhow::Error::from))
    {
        warn!("report kernel event {event}/{state} failed: {e}");
    }
}

fn setup_fp_directories() -> Result<()> {
    utils::ensure_dir_with_perms(
        Path::new(defs::BINARY_DIR),
        Path::new(defs::WORKING_DIR),
        0o755,
    )?;
    Ok(())
}

fn setup_logging() -> Result<()> {
    let log_dir = Path::new(defs::APATCH_LOG_FOLDER);
    if !log_dir.exists() {
        fs::create_dir(log_dir).expect("Failed to create log folder");
        let permissions = fs::Permissions::from_mode(0o700);
        fs::set_permissions(log_dir, permissions).expect("Failed to set permissions");
    }

    let command_string = format!(
        "cd {}; rm -f *.last; [ -f dmesg.log ] && mv dmesg.log dmesg.last; [ -f logcat.log ] && mv logcat.log logcat.last; [ -f locat.log ] && mv locat.log logcat.last; rm -f *.log *.old.log",
        defs::APATCH_LOG_FOLDER
    );
    let result = utils::run_command("sh", &["-c", &command_string], None)?.wait()?;
    if result.success() {
        info!("Successfully rotated logs.");
    } else {
        info!("Failed to rotate logs.");
    }

    let logcat_path = format!("{}logcat.log", defs::APATCH_LOG_FOLDER);
    let dmesg_path = format!("{}dmesg.log", defs::APATCH_LOG_FOLDER);
    let bootlog = fs::File::create(&dmesg_path)?;

    let _ = unsafe {
        Command::new("timeout")
            .process_group(0)
            .pre_exec(|| {
                switch_cgroups();
                Ok(())
            })
            .args(vec![
                "-s",
                "9",
                "45s",
                "logcat",
                "-b",
                "main,system,crash",
                "DrmLibFs:S",
                "-f",
                &logcat_path,
                "logcatcher-bootlog:S",
            ])
            .spawn()
    };
    let _ = unsafe {
        Command::new("timeout")
            .process_group(0)
            .pre_exec(|| {
                switch_cgroups();
                Ok(())
            })
            .args(["-s", "9", "120s", "dmesg", "-w"])
            .stdout(Stdio::from(bootlog))
            .spawn()
    };

    Ok(())
}

fn disable_all_modules_safe() {
    if let Err(e) = module::disable_all_modules() {
        warn!("disable all modules failed: {e}");
    }
}

pub fn on_post_data_fs(superkey: Option<String>) -> Result<()> {
    info!("post-fs-data");
    migrate_legacy_feature_paths();
    migrate_legacy_kernel_config();
    utils::umask(0);
    report_kernel(superkey.clone(), "post-fs-data", "before");

    if let Err(e) = setup_fp_directories() {
        warn!("setup_fp_directories failed: {e}");
    }

    init_load_su_path(&superkey);

    if crate::sepolicy::is_avc_mode() {
        info!("avc_mode enabled, loading minimal base root IPC rules via kernel AVC engine");
        if let Err(e) = crate::avc_policy::init_base_root_rules(superkey.as_deref()) {
            warn!("init avc base root rules failed: {e}");
        }
    } else {
        let mut sepol = get_policy_main(&["magiskpolicy".to_string(), "--live".to_string()])?;
        sepol.magisk_rules();
        apply_folkpatch_extra_rules(&mut sepol);
        sepol
            .to_file("/sys/fs/selinux/load")
            .context("Cannot apply policy")?;
    }

    info!("Re-privilege apd profile after injecting sepolicy");
    supercall::privilege_apd_profile(&superkey);

    // Apply UTS namespace spoofing if configured
    supercall::apply_uts_spoof(&superkey);

    // Apply netisolate config if enabled
    supercall::apply_netisolate(&superkey);

    // Clear all temporary module configs early
    if let Err(e) = crate::module_config::clear_all_temp_configs() {
        warn!("clear temp configs failed: {e}");
    }

    if utils::has_magisk() {
        warn!("Magisk detected, skip post-fs-data!");
        report_kernel(superkey.clone(), "post-fs-data", "after");
        return Ok(());
    }

    setup_logging()?;

    for key in ["KERNELPATCH_VERSION", "KERNEL_VERSION"] {
        match env::var(key) {
            Ok(value) => println!("{key}: {value}"),
            Err(_) => println!("{key} not found"),
        }
    }

    let safe_mode = utils::is_safe_mode(superkey.clone());

    if safe_mode {
        // we should still mount modules.img to `/data/adb/modules` in safe mode
        // becuase we may need to operate the module dir in safe mode
        warn!("safe mode, skip common post-fs-data.d scripts");
        // Not redundant with the disable below: ensure_binaries /
        // handle_updated_modules can still fail with `?` before reaching it,
        // and returning early with modules left enabled risks a bootloop.
        disable_all_modules_safe();
    } else {
        // Then exec common post-fs-data scripts
        if let Err(e) = module::exec_common_scripts("post-fs-data.d", true) {
            warn!("exec common post-fs-data scripts failed: {}", e);
        }
    }
    let module_update_dir = defs::MODULE_UPDATE_DIR; //save module place
    let module_dir = defs::MODULE_DIR; // run modules place
    let module_update_flag = Path::new(defs::WORKING_DIR).join(defs::UPDATE_FILE_NAME); // if update ,there will be renewed modules file
    assets::ensure_binaries().with_context(|| "binary missing")?;

    if Path::new(defs::MODULE_UPDATE_DIR).exists() {
        module::handle_updated_modules()?;
        fs::remove_dir_all(module_update_dir)?;
    }

    if safe_mode {
        warn!("safe mode, skip post-fs-data scripts and disable all modules!");
        disable_all_modules_safe();
        return Ok(());
    }

    if let Err(e) = module::prune_modules() {
        warn!("prune modules failed: {}", e);
    }

    if let Err(e) = restorecon::restorecon() {
        warn!("restorecon failed: {}", e);
    }

    // load sepolicy.rule
    if crate::sepolicy::is_avc_mode() {
        if let Err(e) = module::load_sepolicy_rule_avc(superkey.as_deref()) {
            warn!("load avc sepolicy.rule failed: {e}");
        }
    } else if module::load_sepolicy_rule().is_err() {
        warn!("load sepolicy.rule failed");
    }
    let mount_provider = match crate::folk_mount::resolve_provider() {
        Ok(provider) => provider,
        Err(e) => {
            warn!("Folk Mount mode unreadable, using the built-in engine: {e:#}");
            crate::folk_mount::Provider::Builtin
        }
    };
    let mut metamodule_error = None;
    match mount_provider {
        crate::folk_mount::Provider::Metamodule => {
            if let Err(e) = metamodule::exec_mount_script(module_dir) {
                warn!("execute metamodule mount failed: {e}");
                metamodule_error = Some(format!("{e:#}"));
            }
        }
        crate::folk_mount::Provider::Builtin => {
            info!("Folk Mount: built-in engine deferred to post-mount");
        }
        crate::folk_mount::Provider::None => info!("Folk Mount: mounting is off"),
    }

    if let Err(error) = crate::boot_hide::apply(superkey.clone()) {
        warn!("Boot property policy failed: {error:#}");
    }

    // exec modules post-fs-data scripts
    // TODO: Add timeout
    if let Err(e) = module::exec_stage_script("post-fs-data", true) {
        warn!("exec post-fs-data scripts failed: {}", e);
    }
    if let Err(e) = lua::exec_stage_lua("post-fs-data", true) {
        warn!("Failed to exec post-fs-data lua: {}", e);
    }
    if let Err(e) = lua::exec_plugin_stage("post-fs-data") {
        warn!("Failed to exec plugin post-fs-data: {}", e);
    }
    // load system.prop
    if let Err(e) = module::load_system_prop() {
        warn!("load system.prop failed: {}", e);
    }

    info!("remove update flag");
    let _ = fs::remove_file(module_update_flag);

    run_stage("post-mount", superkey.clone(), true);

    match mount_provider {
        crate::folk_mount::Provider::Builtin => {
            match crate::magic_mount::magic_mount(defs::AP_OVERLAY_SOURCE) {
                Ok(true) => crate::folk_mount::record_provider(mount_provider, "mounted", None),
                Ok(false) => crate::folk_mount::record_provider(mount_provider, "noop", None),
                Err(e) => {
                    log::error!("Folk Mount failed: {e:#}");
                    crate::folk_mount::record_provider(
                        mount_provider,
                        "failed",
                        Some(format!("{e:#}")),
                    );
                }
            }
        }
        crate::folk_mount::Provider::Metamodule => {
            if let Some(error) = metamodule_error {
                crate::folk_mount::record_provider(mount_provider, "failed", Some(error));
            } else {
                crate::folk_mount::record_provider(mount_provider, "mounted", None);
            }
        }
        crate::folk_mount::Provider::None => {
            crate::folk_mount::record_provider(mount_provider, "disabled", None);
        }
    }

    // Modules are mounted here, so their libraries are visible to the monitor and daemons it
    // starts. Startup failures are reported by the guard and never abort post-fs-data.
    #[cfg(target_os = "android")]
    if let Err(e) = crate::zygisk::post_fs_data(superkey.clone()) {
        warn!("FolkZygisk startup failed: {e:#}");
    }

    #[cfg(target_os = "android")]
    if let Err(e) = crate::sui::post_fs_data(crate::utils::is_safe_mode(superkey.clone())) {
        warn!("Sui startup failed: {e:#}");
    }

    report_kernel(superkey, "post-fs-data", "after");

    env::set_current_dir("/").with_context(|| "failed to chdir to /")?;

    Ok(())
}

fn run_stage(stage: &str, superkey: Option<String>, block: bool) {
    utils::umask(0);

    if utils::has_magisk() {
        warn!("Magisk detected, skip {stage}");
        return;
    }

    if utils::is_safe_mode(superkey.clone()) {
        warn!("safe mode, skip {stage} scripts");
        disable_all_modules_safe();
        return;
    }

    // execute metamodule stage script first (priority)
    if let Err(e) = metamodule::exec_stage_script(stage, block) {
        warn!("Failed to exec metamodule {stage} script: {e}");
    }

    if let Err(e) = module::exec_common_scripts(&format!("{stage}.d"), block) {
        warn!("Failed to exec common {stage} scripts: {e}");
    }
    if let Err(e) = module::exec_stage_script(stage, block) {
        warn!("Failed to exec {stage} scripts: {e}");
    }
    if let Err(e) = lua::exec_stage_lua(stage, block) {
        warn!("Failed to exec {stage} lua: {e}");
    }
    if let Err(e) = lua::exec_plugin_stage(stage) {
        warn!("Failed to exec plugin {stage}: {e}");
    }
}

pub fn on_services(superkey: Option<String>) -> Result<()> {
    info!("services");
    migrate_legacy_feature_paths();

    if Path::new(defs::UTS_SPOOF_RETRY_FILE).exists() {
        info!("Retrying deferred UTS spoof apply from services stage");
        supercall::apply_uts_spoof(&superkey);
    }

    run_stage("service", superkey, false);

    #[cfg(target_os = "android")]
    if let Err(e) = crate::zygisk::services() {
        warn!("FolkZygisk service health check failed: {e:#}");
    }

    #[cfg(target_os = "android")]
    if let Err(e) = crate::sui::services() {
        warn!("Sui service health check failed: {e:#}");
    }

    Ok(())
}

fn run_uid_monitor() {
    info!("Trigger run_uid_monitor!");

    let mut command = Command::new("/data/adb/apd");
    utils::background_command(&mut command);
    match command.arg("uid-listener").spawn() {
        Ok(mut child) => {
            thread::spawn(move || {
                let _ = child.wait();
            });
        }
        Err(error) => warn!("Cannot start UID listener: {error}"),
    }
}

pub fn on_boot_completed(superkey: Option<String>) -> Result<()> {
    info!("boot-completed");
    migrate_legacy_feature_paths();

    // Clear UTS spoof boot safety flag — boot completed successfully
    if Path::new(defs::UTS_SPOOF_BOOT_PENDING).exists() {
        let _ = std::fs::remove_file(defs::UTS_SPOOF_BOOT_PENDING);
        info!("UTS spoof boot safety flag cleared");
    }

    run_stage("boot-completed", superkey.clone(), false);

    if Path::new(defs::PATHHIDE_ENABLE_FILE).exists() {
        info!("Applying pathhide from boot-completed stage");
        supercall::apply_pathhide(&superkey);
    }

    if Path::new(defs::UTS_SPOOF_RETRY_FILE).exists() {
        info!("Retrying deferred UTS spoof apply from boot-completed stage");
        supercall::apply_uts_spoof(&superkey);
    }

    if !utils::is_safe_mode(superkey.clone())
        && let Err(error) = crate::mount_cleanup::apply_at_boot()
    {
        warn!("Boot mount cleanup failed: {error:#}");
    }

    // Only a validated injection receipt clears the startup guard; boot completion alone does not.
    #[cfg(target_os = "android")]
    if let Err(error) = crate::zygisk::boot_completed() {
        warn!("FolkZygisk boot receipt failed: {error:#}");
    }

    run_uid_monitor();
    let unresolved = runtime_policy_unresolved(&superkey);
    if unresolved == 0 {
        info!("runtime policy check complete");
    } else {
        warn!("runtime policy check incomplete: {unresolved}");
    }
    Ok(())
}

pub fn on_manager_boot_completed(superkey: Option<String>) -> Result<()> {
    info!("manager boot fallback");
    migrate_legacy_feature_paths();

    let superkey = superkey.or_else(|| {
        info!("Manager boot fallback invoked without explicit authentication key");
        Some("su".to_string())
    });

    if Path::new(defs::UTS_SPOOF_BOOT_PENDING).exists() {
        let _ = std::fs::remove_file(defs::UTS_SPOOF_BOOT_PENDING);
        info!("UTS spoof boot safety flag cleared by manager boot fallback");
    }

    if Path::new(defs::PATHHIDE_ENABLE_FILE).exists() {
        info!("Manager boot fallback: applying pathhide");
        supercall::apply_pathhide(&superkey);
    }

    if Path::new(defs::UTS_SPOOF_ENABLE_FILE).exists()
        || Path::new(defs::UTS_SPOOF_RETRY_FILE).exists()
    {
        info!("Manager boot fallback: applying UTS spoof");
        supercall::apply_uts_spoof(&superkey);
        if Path::new(defs::UTS_SPOOF_BOOT_PENDING).exists() {
            let _ = std::fs::remove_file(defs::UTS_SPOOF_BOOT_PENDING);
            info!("UTS spoof boot safety flag cleared after manager boot fallback apply");
        }
    }

    if Path::new(defs::NETISOLATE_ENABLE_FILE).exists() {
        info!("Manager boot fallback: applying netisolate");
        supercall::apply_netisolate(&superkey);
    }

    if !utils::is_safe_mode(superkey.clone()) {
        crate::boot_hide::apply(superkey.clone())?;
        crate::mount_cleanup::apply_at_boot()?;
    }

    let unresolved = runtime_policy_unresolved(&superkey);
    if unresolved > 0 {
        anyhow::bail!("runtime policy verification incomplete: {unresolved}");
    }
    info!("runtime policy check complete");
    Ok(())
}

pub fn start_uid_listener() -> Result<()> {
    use std::os::{fd::AsRawFd, unix::fs::OpenOptionsExt};
    let listener_lock = fs::OpenOptions::new()
        .write(true)
        .create(true)
        .truncate(false)
        .mode(0o600)
        .custom_flags(libc::O_NOFOLLOW | libc::O_CLOEXEC)
        .open("/data/adb/ap/uid-listener.lock")?;
    if unsafe { libc::flock(listener_lock.as_raw_fd(), libc::LOCK_EX | libc::LOCK_NB) } != 0 {
        let error = std::io::Error::last_os_error();
        if error.raw_os_error() == Some(libc::EWOULDBLOCK) {
            info!("UID listener already running; duplicate invocation ignored");
            return Ok(());
        }
        return Err(error.into());
    }

    info!("start_uid_listener triggered!");
    println!("[start_uid_listener] Registering...");

    // create inotify instance
    const SYS_PACKAGES_LIST_TMP: &str = "/data/system/packages.list.tmp";
    let sys_packages_list_tmp = PathBuf::from(&SYS_PACKAGES_LIST_TMP);
    let dir = PathBuf::from("/data/system");

    let (tx, rx) = std::sync::mpsc::channel();
    let tx_clone = tx.clone();
    let mutex = Arc::new(Mutex::new(()));

    {
        let mutex_clone = mutex.clone();
        thread::spawn(move || {
            let Ok(mut signals) = Signals::new([SIGTERM, SIGINT, SIGPWR]) else {
                warn!("Cannot register UID listener shutdown signals");
                return;
            };
            for sig in signals.forever() {
                log::warn!("[shutdown] Caught signal {sig}, refreshing package list...");
                let skey = c"su";
                refresh_ap_package_list(skey, &mutex_clone);
                if sig == SIGTERM || sig == SIGINT {
                    std::process::exit(0);
                }
            }
        });
    }

    let mut watcher = INotifyWatcher::new(
        move |ev: notify::Result<Event>| match ev {
            Ok(Event {
                kind: EventKind::Modify(ModifyKind::Name(RenameMode::Both)),
                paths,
                ..
            }) => {
                if paths.contains(&sys_packages_list_tmp) {
                    info!("[uid_monitor] System packages list changed, sending to tx...");
                    let _ = tx_clone.send(false);
                }
            }
            Err(err) => warn!("inotify error: {err}"),
            _ => (),
        },
        Config::default(),
    )?;

    watcher.watch(dir.as_ref(), RecursiveMode::NonRecursive)?;

    // Register first, so changes during the initial refresh remain queued.
    refresh_ap_package_list(c"su", &mutex);

    let mut debounce = false;
    while let Ok(delayed) = rx.recv() {
        if delayed {
            debounce = false;
            let skey = c"su";
            refresh_ap_package_list(skey, &mutex);
            report_kernel(None, "uid_listener", "package-list-updated");
        } else if !debounce {
            thread::sleep(Duration::from_secs(1));
            debounce = true;
            tx.send(true)?;
        }
    }

    Ok(())
}

/// Emulate a system reboot: restart the Android framework (`stop` / `start`)
/// and re-apply the service stage. Used by jailbreak mode so that a runtime-loaded
/// `kernelpatch.ko` stays active (a full reboot would drop it).
pub fn soft_reboot(superkey: Option<String>) -> Result<()> {
    use std::process::Command;

    // Detach from the caller (app root shell) first: `stop` tears down the
    // framework including the app/zygote tree this process was spawned from, so
    // without daemonizing the `start` below would never be reached.
    utils::daemonize()?;

    info!("emulating soft reboot!");
    utils::switch_mnt_ns(1)?;
    std::env::set_current_dir("/").with_context(|| "failed to chdir to /")?;

    if let Err(e) = crate::resetprop::set_prop("sys.boot_completed", "0") {
        warn!("reset boot completed failed: {e}");
    }

    // A failed monitor can stay alive without tracing and keeps the runtime lock; end it at the
    // cycle boundary so the next post-fs-data can make a fresh attempt.
    #[cfg(target_os = "android")]
    if let Err(e) = crate::zygisk::prepare_soft_reboot() {
        warn!("Could not stop failed FolkZygisk monitor before soft reboot: {e:#}");
    }

    info!("stop");
    let status = Command::new("stop").status().context("stop failed")?;
    if !status.success() {
        warn!("stop exited with status: {status}");
    }

    // The framework restart starts a new userspace cycle; post-fs-data below must be allowed
    // to attempt startup again within the same kernel boot.
    #[cfg(target_os = "android")]
    if let Err(e) = crate::startup_epoch::advance_soft_reboot() {
        warn!("Could not advance the userspace startup epoch: {e:#}");
    }

    info!("post-fs-data");
    // Never abort the soft reboot here: the framework must always be restarted.
    // The daemonized stdin (dev null) keeps the supercall/truncate redirects from
    // blocking, so re-applying the boot stages is safe.
    if let Err(e) = on_post_data_fs(superkey.clone()) {
        warn!("post-fs-data failed during soft reboot: {e:#}");
    }

    info!("start");
    let status = Command::new("start").status().context("start failed")?;
    if !status.success() {
        warn!("start exited with status: {status}");
    }

    info!("services");
    on_services(superkey.clone())?;

    // A real boot fires boot-completed once the framework is up; do the same.
    wait_boot_completed(Duration::from_secs(120));
    run_stage("boot-completed", superkey, false);
    run_uid_monitor();

    Ok(())
}

/// Block until `sys.boot_completed` is `1`, or `timeout` elapses.
fn wait_boot_completed(timeout: Duration) {
    let step = Duration::from_secs(1);
    let mut waited = Duration::ZERO;
    while utils::getprop("sys.boot_completed").as_deref() != Some("1") {
        if waited >= timeout {
            warn!("sys.boot_completed not set after {timeout:?}, run boot-completed anyway");
            return;
        }
        thread::sleep(step);
        waited += step;
    }
}

#[cfg(test)]
mod tests {
    use super::add_config_value;

    #[test]
    fn adds_config_value_preserving_existing_entries() {
        assert_eq!(
            add_config_value("foo=bar", "selinux_mode", "selinux_hide").as_deref(),
            Some("foo=bar\nselinux_mode=selinux_hide\n")
        );
        assert_eq!(
            add_config_value("foo=bar\n", "global_namespace", "1").as_deref(),
            Some("foo=bar\nglobal_namespace=1\n")
        );
        assert_eq!(
            add_config_value("", "selinux_mode", "selinux_hide").as_deref(),
            Some("selinux_mode=selinux_hide\n")
        );
    }

    #[test]
    fn keeps_existing_config_key() {
        assert_eq!(add_config_value("selinux_mode=magiskpolicy\n", "selinux_mode", "selinux_hide"), None);
        assert_eq!(add_config_value(" selinux_mode = avc_mode\n", "selinux_mode", "selinux_hide"), None);
        assert_eq!(add_config_value("global_namespace=0\n", "global_namespace", "1"), None);
    }
}
