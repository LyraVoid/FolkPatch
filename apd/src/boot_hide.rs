use crate::{defs, resetprop, utils};
use anyhow::{Context, Result, ensure};
use clap::Subcommand;
use std::{fs, io::ErrorKind, path::Path};

const PROPERTIES: &[(&str, &str)] = &[
    ("ro.boot.vbmeta.device_state", "locked"),
    ("ro.boot.verifiedbootstate", "green"),
    ("ro.boot.flash.locked", "1"),
    ("ro.boot.veritymode", "enforcing"),
    ("vendor.boot.vbmeta.device_state", "locked"),
    ("vendor.boot.verifiedbootstate", "green"),
    ("ro.boot.warranty_bit", "0"),
    ("ro.warranty_bit", "0"),
    ("ro.vendor.boot.warranty_bit", "0"),
    ("ro.vendor.warranty_bit", "0"),
    ("ro.secureboot.lockstate", "locked"),
    ("ro.boot.realmebootstate", "green"),
    ("ro.boot.realme.lockstate", "1"),
    ("ro.debuggable", "0"),
    ("ro.adb.secure", "1"),
    ("ro.secure", "1"),
];

#[derive(Debug, Subcommand)]
pub enum Operation {
    Status,
    Enable,
    Disable,
}

pub fn configured() -> bool {
    Path::new(defs::HIDE_SERVICE_FILE).exists()
        || Path::new(defs::LEGACY_HIDE_SERVICE_FILE).exists()
}

pub fn active() -> bool {
    configured() && properties_match(utils::getprop)
}

fn properties_match(mut get: impl FnMut(&str) -> Option<String>) -> bool {
    PROPERTIES
        .iter()
        .all(|(key, expected)| get(key).is_none_or(|value| value == *expected))
        && get("service.adb.root").is_none()
}

pub fn apply(superkey: Option<String>) -> Result<()> {
    if !configured() || utils::is_safe_mode(superkey) {
        return Ok(());
    }
    for &(key, expected) in PROPERTIES {
        if utils::getprop(key).is_some_and(|value| value != expected) {
            resetprop::set_prop(key, expected)?;
        }
    }
    if utils::getprop("service.adb.root").is_some() {
        resetprop::delete_prop("service.adb.root")?;
    }
    ensure!(
        properties_match(utils::getprop),
        "Boot property policy verification failed"
    );
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::properties_match;

    #[test]
    fn missing_properties_do_not_mask_a_known_mismatch() {
        assert!(properties_match(|_| None));
        assert!(!properties_match(
            |key| (key == "ro.secure").then(|| "0".into())
        ));
    }
}

pub fn run(operation: Operation, superkey: Option<String>) -> Result<()> {
    ensure!(unsafe { libc::geteuid() } == 0, "Root is required");
    match operation {
        Operation::Status => println!(
            "{}",
            serde_json::json!({ "configured": configured(), "active": active() })
        ),
        Operation::Enable => {
            fs::create_dir_all(defs::WORKING_DIR)?;
            utils::write_runtime_config(defs::HIDE_SERVICE_FILE, b"")?;
            apply(superkey)?;
        }
        Operation::Disable => {
            for path in [defs::LEGACY_HIDE_SERVICE_FILE, defs::HIDE_SERVICE_FILE] {
                match fs::remove_file(path) {
                    Ok(()) => (),
                    Err(error) if error.kind() == ErrorKind::NotFound => (),
                    Err(error) => return Err(error).with_context(|| format!("Remove {path}")),
                }
            }
        }
    }
    Ok(())
}
