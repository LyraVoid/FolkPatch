//! Read the signer certificate of an installed APK's v2 signature block.
//!
//! Sui's root server re-checks the manager package and its certificate before it
//! grants management access, so apd records the same identity when it registers
//! the manager.

use anyhow::{Result, ensure};
use std::io::{Read, Seek, SeekFrom};

pub fn get_apk_signature(apk: &str) -> Result<(u32, String)> {
    let mut buffer = [0u8; 0x10];
    let mut size4 = [0u8; 4];
    let mut size8 = [0u8; 8];
    let mut size_of_block = [0u8; 8];

    let mut file = std::fs::File::open(apk)?;

    let mut i = 0u64;
    loop {
        let mut n = [0u8; 2];
        file.seek(SeekFrom::End(-(i as i64) - 2))?;
        file.read_exact(&mut n)?;

        let n = u16::from_le_bytes(n);
        if u64::from(n) == i {
            file.seek(SeekFrom::Current(-22))?;
            file.read_exact(&mut size4)?;

            if u32::from_le_bytes(size4) ^ 0xcafe_babe_u32 == 0xccfb_f1ee_u32 {
                if i > 0 {
                    log::warn!("APK comment length is {i}");
                }
                break;
            }
        }

        ensure!(i < 0xffff, "not a zip file");

        i += 1;
    }

    file.seek(SeekFrom::Current(12))?;
    // Offset of the APK Signing Block.
    file.read_exact(&mut size4)?;
    file.seek(SeekFrom::Start(u64::from(u32::from_le_bytes(size4)) - 0x18))?;

    file.read_exact(&mut size8)?;
    file.read_exact(&mut buffer)?;

    ensure!(&buffer == b"APK Sig Block 42", "Can not found sig block");

    let pos = u64::from(u32::from_le_bytes(size4)) - (u64::from_le_bytes(size8) + 0x8);
    file.seek(SeekFrom::Start(pos))?;
    file.read_exact(&mut size_of_block)?;

    ensure!(size_of_block == size8, "not a signed apk");

    let mut v2_signing: Option<(u32, String)> = None;
    let mut v3_signing_exist = false;
    let mut v3_1_signing_exist = false;

    loop {
        let mut id = [0u8; 4];
        let mut offset = 4u32;

        file.read_exact(&mut size8)?; // sequence length
        if size8 == size_of_block {
            break;
        }

        file.read_exact(&mut id)?;
        let id = u32::from_le_bytes(id);
        if id == 0x7109_871a_u32 {
            v2_signing = Some(calc_cert_sha256(&mut file, &mut size4, &mut offset)?);
        } else if id == 0xf053_68c0_u32 {
            v3_signing_exist = true;
        } else if id == 0x1b93_ad61_u32 {
            v3_1_signing_exist = true;
        }

        file.seek(SeekFrom::Current(
            i64::from_le_bytes(size8) - i64::from(offset),
        ))?;
    }

    if v3_signing_exist || v3_1_signing_exist {
        return Err(anyhow::anyhow!("Unexpected v3 signature found!"));
    }

    v2_signing.ok_or_else(|| anyhow::anyhow!("No signature found!"))
}

fn calc_cert_sha256(
    file: &mut std::fs::File,
    size4: &mut [u8; 4],
    offset: &mut u32,
) -> Result<(u32, String)> {
    file.read_exact(size4)?; // signer-sequence length
    file.read_exact(size4)?; // signer length
    file.read_exact(size4)?; // signed data length
    *offset += 0x4 * 3;

    file.read_exact(size4)?; // digests-sequence length
    let pos = u32::from_le_bytes(*size4);
    file.seek(SeekFrom::Current(i64::from(pos)))?;
    *offset += 0x4 + pos;

    file.read_exact(size4)?; // certificates length
    file.read_exact(size4)?; // certificate length
    *offset += 0x4 * 2;

    let cert_len = u32::from_le_bytes(*size4);
    let mut cert: Vec<u8> = vec![0; cert_len as usize];
    file.read_exact(&mut cert)?;
    *offset += cert_len;

    Ok((cert_len, sha256::digest(&cert)))
}
