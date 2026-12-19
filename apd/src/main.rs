mod apd;
mod apk_sign;
mod assets;
mod avc_policy;
mod boot_hide;
mod cli;
mod defs;
mod event;
mod folk_mount;
mod insmod;
mod late_load;
mod lua;
mod magic_mount;
mod magica;
mod metamodule;
mod module;
mod module_config;
mod module_icon;
mod mount_cleanup;
mod package;
mod plugin;
#[cfg(any(target_os = "linux", target_os = "android"))]
mod pty;
mod resetprop;
mod restorecon;
mod sepolicy;
mod startup_epoch;
mod sui;
mod sui_assets;
mod supercall;
mod utils;
mod zygisk;
mod zygisk_assets;
fn main() -> anyhow::Result<()> {
    cli::run()
}
