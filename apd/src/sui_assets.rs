//! Embedded Sui payload assets.
//!
//! Gradle stages the packaged payload under `apd/assets/sui` before cargo
//! builds apd. The file list is fixed so a partial build cannot install half a
//! payload; a host-only build embeds nothing and reports Sui as unavailable.

use anyhow::{Context, Result, ensure};

pub const FILES: [&str; 12] = [
    "bin/sui",
    "bin/sepolicy_checker",
    "librish.so",
    "zygisk.so",
    "zygisk.armeabi-v7a.so",
    "sui.dex",
    "sepolicy.rule",
    "rish",
    "licenses/LICENSE",
    "licenses/UPSTREAM.md",
    "licenses/api_LICENSE",
    "payload.json",
];

include!(concat!(env!("OUT_DIR"), "/sui_assets.rs"));

pub fn embedded_files() -> Result<Vec<(String, Vec<u8>)>> {
    ensure!(
        EMBEDDED.len() == FILES.len(),
        "Sui payload assets are not embedded in this build"
    );
    let mut files = Vec::with_capacity(FILES.len());
    for expected in FILES {
        let bytes = EMBEDDED
            .iter()
            .find(|(name, _)| *name == expected)
            .map(|(_, bytes)| (*bytes).to_vec())
            .with_context(|| format!("Missing embedded Sui asset: {expected}"))?;
        ensure!(!bytes.is_empty(), "Empty embedded Sui asset: {expected}");
        files.push((expected.to_owned(), bytes));
    }
    Ok(files)
}
