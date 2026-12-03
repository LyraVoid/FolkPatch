package me.bmax.apatch.data.backup

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

const val BACKUP_TIMESTAMP_PATTERN = "yyyyMMdd_HHmmss"

private val TIMESTAMP_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern(BACKUP_TIMESTAMP_PATTERN, Locale.ROOT)

private val UNSAFE_SEGMENT_CHARS = Regex("[^A-Za-z0-9._-]")

private val REPEATED_DOTS = Regex("\\.{2,}")

fun backupTimestamp(epochMs: Long, zone: ZoneId = ZoneOffset.UTC): String =
    TIMESTAMP_FORMATTER.format(Instant.ofEpochMilli(epochMs).atZone(zone))

fun parseBackupTimestamp(value: String, zone: ZoneId = ZoneOffset.UTC): Long? = try {
    LocalDateTime.parse(value, TIMESTAMP_FORMATTER).atZone(zone).toInstant().toEpochMilli()
} catch (e: DateTimeParseException) {
    null
}

fun backupIsoTimestamp(epochMs: Long): String =
    DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(epochMs))

fun sanitizeSegment(raw: String): String {
    val cleaned = raw.trim()
        .replace(UNSAFE_SEGMENT_CHARS, "_")
        .replace(REPEATED_DOTS, ".")
        .trim('.')
    return cleaned.ifEmpty { "_" }
}

const val MODULE_MARKER_INSTALLER = "installer"

const val MODULE_MARKER_SNAPSHOT = "snapshot"

fun moduleArchiveName(
    moduleId: String,
    versionName: String,
    versionCode: Int,
    epochMs: Long,
    marker: String = MODULE_MARKER_SNAPSHOT,
): String =
    "${sanitizeSegment(moduleId)}-${sanitizeSegment(marker)}-${sanitizeSegment(versionName)}-$versionCode-${backupTimestamp(epochMs)}.zip"

fun moduleMetaFileName(zipFileName: String): String =
    zipFileName.removeSuffix(".zip") + ".meta.json"

fun allowlistFileName(epochMs: Long): String =
    "allowlist-${backupTimestamp(epochMs)}.json"

const val BOOT_MARKER_STOCK = "stock"

const val BOOT_MARKER_PATCHED = "patched"

const val BOOT_MARKER_CURRENT = "current"

fun bootBackupName(partition: String, sha1: String, marker: String = BOOT_MARKER_STOCK): String =
    "${sanitizeSegment(partition)}-${sanitizeSegment(marker)}-${sanitizeSegment(sha1)}.img"

fun bootMetaFileName(imgFileName: String): String =
    imgFileName.removeSuffix(".img") + ".meta.json"

fun moduleRelativePath(moduleId: String, fileName: String): String =
    "modules/${sanitizeSegment(moduleId)}/${sanitizeSegment(fileName)}"

fun remotePathFor(kind: BackupKind, moduleId: String?, fileName: String): String = when (kind) {
    BackupKind.MODULE -> "modules/${sanitizeSegment(moduleId.orEmpty())}/${sanitizeSegment(fileName)}"
    BackupKind.ALLOWLIST -> "allowlist/${sanitizeSegment(fileName)}"
    BackupKind.BOOT -> "boot/${sanitizeSegment(fileName)}"
}
