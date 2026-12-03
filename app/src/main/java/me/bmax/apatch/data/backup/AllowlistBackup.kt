package me.bmax.apatch.data.backup

import me.bmax.apatch.Natives
import me.bmax.apatch.util.PkgConfig
import org.json.JSONArray
import org.json.JSONObject

const val ALLOWLIST_SCHEMA = "folkpatch.allowlist"

data class AllowlistEntryDto(
    val packageName: String,
    val exclude: Int,
    val allow: Int,
    val uid: Int,
    val toUid: Int,
    val scontext: String,
)

data class AllowlistDocument(
    val exportedAt: String,
    val appVersion: String,
    val entries: List<AllowlistEntryDto>,
) {
    fun toJson(): String {
        val array = JSONArray()
        for (entry in entries) {
            array.put(entry.toJson())
        }
        val json = JSONObject()
        json.put("schema", ALLOWLIST_SCHEMA)
        json.put("version", BACKUP_FORMAT_VERSION)
        json.put("exportedAt", exportedAt)
        json.put("appVersion", appVersion)
        json.put("entries", array)
        return json.toString(2)
    }

    fun validate(): Result<Unit> = parseBackupDocument {
        if (entries.isEmpty()) {
            throw BackupFormatException(BackupFormatError.EMPTY, "allow-list document has no entries")
        }
        entries.forEach { it.validate() }
    }

    companion object {
        fun fromJson(json: String): Result<AllowlistDocument> = parseBackupDocument {
            val obj = parseBackupObject(json)
            obj.requireSchemaVersion(ALLOWLIST_SCHEMA)
            val array = obj.optJSONArray("entries")
                ?: throw BackupFormatException(BackupFormatError.MALFORMED, "missing entries array")
            val entries = ArrayList<AllowlistEntryDto>(array.length())
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index)
                    ?: throw BackupFormatException(
                        BackupFormatError.MALFORMED,
                        "entry $index is not an object",
                    )
                entries += parseEntry(item)
            }
            val document = AllowlistDocument(
                exportedAt = obj.optString("exportedAt", ""),
                appVersion = obj.optString("appVersion", ""),
                entries = entries,
            )
            document.validate().getOrThrow()
            document
        }

        private fun parseEntry(item: JSONObject): AllowlistEntryDto = AllowlistEntryDto(
            packageName = item.requireString("packageName"),
            exclude = item.optInt("exclude", 0),
            allow = item.optInt("allow", 0),
            uid = item.requireInt("uid"),
            toUid = item.optInt("toUid", 0),
            scontext = item.optString("scontext", ""),
        )
    }
}

private fun AllowlistEntryDto.toJson(): JSONObject {
    val json = JSONObject()
    json.put("packageName", packageName)
    json.put("exclude", exclude)
    json.put("allow", allow)
    json.put("uid", uid)
    json.put("toUid", toUid)
    json.put("scontext", scontext)
    return json
}

private fun AllowlistEntryDto.validate() {
    if (packageName.isBlank()) {
        throw BackupFormatException(BackupFormatError.INVALID_FIELD, "entry package must not be blank")
    }
    if (uid < 0) {
        throw BackupFormatException(BackupFormatError.INVALID_FIELD, "uid must not be negative")
    }
    if (exclude !in 0..1) {
        throw BackupFormatException(BackupFormatError.INVALID_FIELD, "exclude out of range: $exclude")
    }
    if (allow !in 0..1) {
        throw BackupFormatException(BackupFormatError.INVALID_FIELD, "allow out of range: $allow")
    }
}

fun PkgConfig.Config.toDto(): AllowlistEntryDto = AllowlistEntryDto(
    packageName = pkg,
    exclude = exclude,
    allow = allow,
    uid = profile.uid,
    toUid = profile.toUid,
    scontext = profile.scontext,
)

fun AllowlistEntryDto.toConfig(): PkgConfig.Config = PkgConfig.Config(
    pkg = packageName,
    exclude = exclude,
    allow = allow,
    profile = Natives.Profile(uid = uid, toUid = toUid, scontext = scontext),
)
