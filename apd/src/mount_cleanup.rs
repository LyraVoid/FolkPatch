use crate::{defs, utils};
use anyhow::{Context, Result, bail, ensure};
use clap::Subcommand;
use rustix::mount::{UnmountFlags, unmount};
use std::{fs, io::ErrorKind, path::Path, process::Command};

#[derive(Debug, Clone, Subcommand)]
pub enum Operation {
    Status,
    Save {
        #[arg(action = clap::ArgAction::Set)]
        enabled: bool,
        paths: String,
    },
    Run,
}

fn paths(text: &str) -> Result<Vec<&str>> {
    let mut paths = Vec::new();
    for path in text.lines().map(str::trim).filter(|path| !path.is_empty()) {
        ensure!(
            path.starts_with('/')
                && path.len() <= 4095
                && !path.chars().any(char::is_control)
                && path[1..]
                    .split('/')
                    .all(|part| !matches!(part, "" | "." | ".."))
                && !matches!(path, "/proc" | "/sys" | "/dev" | "/data" | "/data/adb")
                && !["/proc/", "/sys/", "/dev/", "/data/adb/"]
                    .iter()
                    .any(|prefix| path.starts_with(prefix)),
            "Invalid mount cleanup path: {path}"
        );
        if !paths.contains(&path) {
            paths.push(path);
        }
    }
    paths.sort_by_key(|path| std::cmp::Reverse(path.matches('/').count()));
    Ok(paths)
}

fn read_paths() -> Result<String> {
    match fs::read_to_string(defs::UMOUNT_PATH_FILE) {
        Ok(text) => Ok(text),
        Err(error) if error.kind() == ErrorKind::NotFound => {
            match fs::read_to_string(defs::LEGACY_UMOUNT_PATH_FILE) {
                Ok(text) => Ok(text),
                Err(error) if error.kind() == ErrorKind::NotFound => Ok(String::new()),
                Err(error) => Err(error.into()),
            }
        }
        Err(error) => Err(error.into()),
    }
}

pub fn configured() -> bool {
    Path::new(defs::UMOUNT_SERVICE_FILE).exists()
        || Path::new(defs::LEGACY_UMOUNT_SERVICE_FILE).exists()
}

pub fn last_result() -> Option<String> {
    fs::read_to_string(defs::UMOUNT_RESULT_FILE).ok()
}

pub fn run(operation: Operation) -> Result<()> {
    ensure!(unsafe { libc::geteuid() } == 0, "Root is required");
    match operation {
        Operation::Status => println!(
            "{}",
            serde_json::json!({
                "configured": configured(),
                "paths": read_paths()?,
                "has_run": last_result().is_some(),
                "last_error": last_result(),
            })
        ),
        Operation::Save {
            enabled,
            paths: text,
        } => {
            let normalized = paths(&text)?.join("\n");
            fs::create_dir_all(defs::WORKING_DIR)?;
            utils::write_runtime_config(defs::UMOUNT_PATH_FILE, normalized.as_bytes())?;
            if enabled {
                utils::write_runtime_config(defs::UMOUNT_SERVICE_FILE, b"")?;
            } else {
                for path in [defs::LEGACY_UMOUNT_SERVICE_FILE, defs::UMOUNT_SERVICE_FILE] {
                    match fs::remove_file(path) {
                        Ok(()) => (),
                        Err(error) if error.kind() == ErrorKind::NotFound => (),
                        Err(error) => return Err(error).with_context(|| format!("Remove {path}")),
                    }
                }
            }
        }
        Operation::Run => {
            let text = read_paths()?;
            let paths = paths(&text)?;
            if !configured() || paths.is_empty() {
                return Ok(());
            }
            let mut failed = Vec::new();
            for path in paths {
                match fs::canonicalize(path) {
                    Ok(resolved) if resolved == Path::new(path) => (),
                    Ok(_) => {
                        failed.push(format!("{path}: path contains a symbolic link"));
                        continue;
                    }
                    Err(error) if error.kind() == ErrorKind::NotFound => continue,
                    Err(error) => {
                        failed.push(format!("{path}: {error}"));
                        continue;
                    }
                }
                match unmount(path, UnmountFlags::DETACH) {
                    Ok(()) | Err(rustix::io::Errno::INVAL | rustix::io::Errno::NOENT) => (),
                    Err(error) => failed.push(format!("{path}: {error}")),
                }
            }
            if !failed.is_empty() {
                bail!("Mount cleanup failed: {}", failed.join(", "));
            }
        }
    }
    Ok(())
}

pub fn apply_at_boot() -> Result<()> {
    if !configured() {
        return Ok(());
    }
    let mut command = Command::new(std::env::current_exe()?);
    command.args(["mount-cleanup", "run"]);
    let result = command
        .output()
        .context("Start mount cleanup")
        .and_then(|output| {
            ensure!(
                output.status.success(),
                "Mount cleanup exited {}: {}",
                output.status,
                String::from_utf8_lossy(&output.stderr).trim()
            );
            Ok(())
        });
    let message = result
        .as_ref()
        .err()
        .map(|error| format!("{error:#}"))
        .unwrap_or_default();
    if let Err(error) = utils::write_runtime_config(defs::UMOUNT_RESULT_FILE, message.as_bytes()) {
        log::warn!("Record mount cleanup result: {error:#}");
    }
    result
}

#[cfg(test)]
mod tests {
    use super::paths;

    #[test]
    fn normalizes_paths_without_accepting_root_or_dot_segments() {
        assert_eq!(
            paths(" /mnt/a\n/mnt/a/b\n/mnt/a\n").unwrap(),
            ["/mnt/a/b", "/mnt/a"]
        );
        for invalid in [
            "/",
            "relative",
            "/mnt/../system",
            "/mnt//a",
            "/proc/self",
            "/data/adb",
        ] {
            assert!(paths(invalid).is_err());
        }
    }
}
