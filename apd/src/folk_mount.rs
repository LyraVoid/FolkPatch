//! Folk Mount provider selection, configuration and boot status.

use std::fs;
use std::io::Write;
use std::path::Path;

use anyhow::{Context, Result, bail};
use log::warn;
use serde::{Deserialize, Serialize};
use serde_json::json;

use crate::defs;

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum MountMode {
    Auto,
    Builtin,
    Metamodule,
    Off,
}

impl MountMode {
    #[must_use]
    pub const fn as_str(self) -> &'static str {
        match self {
            Self::Auto => "auto",
            Self::Builtin => "builtin",
            Self::Metamodule => "metamodule",
            Self::Off => "off",
        }
    }

    #[must_use]
    pub fn parse(value: &str) -> Option<Self> {
        match value.trim() {
            "auto" => Some(Self::Auto),
            "builtin" => Some(Self::Builtin),
            "metamodule" => Some(Self::Metamodule),
            "off" => Some(Self::Off),
            _ => None,
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum Provider {
    Builtin,
    Metamodule,
    None,
}

impl Provider {
    #[must_use]
    pub const fn as_str(self) -> &'static str {
        match self {
            Self::Builtin => "builtin",
            Self::Metamodule => "metamodule",
            Self::None => "none",
        }
    }
}

#[derive(Debug, Clone, Default, Deserialize, Serialize)]
pub struct RuntimeRecord {
    pub boot_id: String,
    pub provider: Option<String>,
    pub result: String,
    pub error: Option<String>,
}

/// Read the configured mode. A fresh install or an upgrade without a mode file
/// keeps the previous behaviour: the legacy magic-mount switch means builtin,
/// otherwise `auto`.
pub fn read_mount_mode() -> Result<MountMode> {
    read_mount_mode_at(Path::new(defs::FOLK_MOUNT_CONFIG))
}

fn read_mount_mode_at(path: &Path) -> Result<MountMode> {
    match fs::read_to_string(path) {
        Ok(content) => Ok(MountMode::parse(&content).unwrap_or_else(|| {
            warn!(
                "invalid Folk Mount mode {:?} in {}, falling back to auto",
                content.trim(),
                path.display()
            );
            MountMode::Auto
        })),
        Err(e) if e.kind() == std::io::ErrorKind::NotFound => {
            let mode = if Path::new(defs::MAGIC_MOUNT_FILE).exists() {
                MountMode::Builtin
            } else {
                MountMode::Auto
            };
            if let Err(e) = write_mount_mode_at(path, mode) {
                warn!("Folk Mount: could not persist the default mode: {e:#}");
            }
            Ok(mode)
        }
        Err(e) => Err(e).with_context(|| format!("failed to read {}", path.display())),
    }
}

fn write_atomic(path: &Path, contents: &[u8]) -> Result<()> {
    let dir = path.parent().context("atomic write target has no parent")?;
    fs::create_dir_all(dir).with_context(|| format!("failed to create {}", dir.display()))?;
    let mut tmp = tempfile::Builder::new()
        .prefix(".folk_mount.")
        .tempfile_in(dir)
        .with_context(|| format!("failed to create temp file in {}", dir.display()))?;
    tmp.write_all(contents)?;
    tmp.as_file().sync_all()?;
    tmp.persist(path)
        .with_context(|| format!("failed to persist {}", path.display()))?;
    fs::File::open(dir).and_then(|handle| handle.sync_all())?;
    Ok(())
}

pub fn write_mount_mode(mode: MountMode) -> Result<()> {
    write_mount_mode_at(Path::new(defs::FOLK_MOUNT_CONFIG), mode)
}

fn write_mount_mode_at(path: &Path, mode: MountMode) -> Result<()> {
    write_atomic(path, format!("{}\n", mode.as_str()).as_bytes())
}

pub fn metamodule_state() -> (Option<String>, bool) {
    let Some(path) = crate::metamodule::get_metamodule_path() else {
        return (None, false);
    };
    let enabled =
        !path.join(defs::DISABLE_FILE_NAME).exists() && !path.join(defs::REMOVE_FILE_NAME).exists();
    let id = path
        .file_name()
        .and_then(|name| name.to_str())
        .map(ToString::to_string);
    (id, enabled)
}

const fn provider_for(mode: MountMode, metamodule_enabled: bool) -> Provider {
    match mode {
        MountMode::Off => Provider::None,
        MountMode::Metamodule => Provider::Metamodule,
        MountMode::Auto if metamodule_enabled => Provider::Metamodule,
        MountMode::Builtin | MountMode::Auto => Provider::Builtin,
    }
}

pub fn resolve_provider() -> Result<Provider> {
    let mode = read_mount_mode()?;
    let (_, metamodule_enabled) = metamodule_state();
    Ok(provider_for(mode, metamodule_enabled))
}

fn current_boot_id() -> Option<String> {
    fs::read_to_string("/proc/sys/kernel/random/boot_id")
        .ok()
        .map(|value| value.trim().to_string())
}

fn sanitize(value: &str) -> String {
    value.replace(['\n', '\r'], " ")
}

pub fn record_provider(provider: Provider, result: &str, error: Option<String>) {
    let record = RuntimeRecord {
        boot_id: current_boot_id().unwrap_or_default(),
        provider: Some(provider.as_str().to_string()),
        result: result.to_string(),
        error: error.map(|value| sanitize(&value)),
    };
    if let Err(e) = write_runtime(&record) {
        warn!("Folk Mount: failed to record runtime state: {e:#}");
    }
}

fn write_runtime(record: &RuntimeRecord) -> Result<()> {
    let mut bytes = serde_json::to_vec(record)?;
    bytes.push(b'\n');
    write_atomic(Path::new(defs::FOLK_MOUNT_RUNTIME), &bytes)
}

fn read_runtime() -> Option<RuntimeRecord> {
    let bytes = fs::read(defs::FOLK_MOUNT_RUNTIME).ok()?;
    serde_json::from_slice(&bytes).ok()
}

pub fn print_status(json: bool) -> Result<()> {
    let (metamodule_id, metamodule_enabled) = metamodule_state();
    let (configured_mode, config_error) = match read_mount_mode() {
        Ok(mode) => (Some(mode), None),
        Err(e) => (None, Some(format!("{e:#}"))),
    };
    let next_provider = configured_mode.map(|mode| provider_for(mode, metamodule_enabled));

    let boot_id = current_boot_id();
    let runtime = read_runtime();
    let (boot_id, boot_provider, boot_result, runtime_error) = match (&runtime, &boot_id) {
        (Some(record), Some(current)) if &record.boot_id == current => (
            Some(record.boot_id.clone()),
            record.provider.clone(),
            if record.result.is_empty() {
                "unknown".to_string()
            } else {
                record.result.clone()
            },
            record.error.clone(),
        ),
        _ => (None, None, "unknown".to_string(), None),
    };
    let error = config_error.or(runtime_error);

    let stdout = std::io::stdout();
    let mut out = stdout.lock();
    if json {
        writeln!(
            out,
            "{}",
            json!({
                "schema_version": 1,
                "configured_mode": configured_mode.map(MountMode::as_str),
                "next_provider": next_provider.map(Provider::as_str),
                "metamodule_id": metamodule_id,
                "metamodule_enabled": metamodule_enabled,
                "boot_id": boot_id,
                "boot_provider": boot_provider,
                "boot_result": boot_result,
                "error": error,
            })
        )?;
    } else {
        writeln!(out, "schema_version=1")?;
        writeln!(
            out,
            "configured_mode={}",
            configured_mode.map_or("", MountMode::as_str)
        )?;
        writeln!(
            out,
            "next_provider={}",
            next_provider.map_or("", Provider::as_str)
        )?;
        writeln!(
            out,
            "metamodule_id={}",
            metamodule_id.as_deref().unwrap_or("")
        )?;
        writeln!(out, "metamodule_enabled={metamodule_enabled}")?;
        writeln!(out, "boot_id={}", boot_id.as_deref().unwrap_or(""))?;
        writeln!(
            out,
            "boot_provider={}",
            boot_provider.as_deref().unwrap_or("")
        )?;
        writeln!(out, "boot_result={boot_result}")?;
        writeln!(out, "error={}", error.as_deref().unwrap_or(""))?;
    }
    out.flush()?;
    Ok(())
}

pub fn set_mode(mode: &str) -> Result<()> {
    let Some(parsed) = MountMode::parse(mode) else {
        bail!("invalid mount mode {mode:?}; expected one of: auto, builtin, metamodule, off");
    };
    write_mount_mode(parsed)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parses_every_supported_mode() {
        assert_eq!(MountMode::parse("auto"), Some(MountMode::Auto));
        assert_eq!(MountMode::parse(" builtin\n"), Some(MountMode::Builtin));
        assert_eq!(MountMode::parse("metamodule"), Some(MountMode::Metamodule));
        assert_eq!(MountMode::parse("off"), Some(MountMode::Off));
        assert_eq!(MountMode::parse("nomount"), None);
    }

    #[test]
    fn auto_prefers_an_enabled_metamodule() {
        assert_eq!(provider_for(MountMode::Auto, true), Provider::Metamodule);
        assert_eq!(provider_for(MountMode::Auto, false), Provider::Builtin);
        assert_eq!(provider_for(MountMode::Builtin, true), Provider::Builtin);
        assert_eq!(
            provider_for(MountMode::Metamodule, false),
            Provider::Metamodule
        );
        assert_eq!(provider_for(MountMode::Off, true), Provider::None);
    }
}
