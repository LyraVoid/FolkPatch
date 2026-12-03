package me.bmax.apatch.data.backup

import java.io.File

enum class BackupKind(val value: String) {
    MODULE("module"),
    ALLOWLIST("allowlist"),
    BOOT("boot");

    companion object {
        fun fromValue(value: String?): BackupKind? = entries.firstOrNull { it.value == value }
    }
}

enum class BackupOrigin(val value: String) {
    ARCHIVED_INSTALLER("archived_installer"),

    SNAPSHOT("snapshot"),

    EXPORTED("exported");

    companion object {
        fun fromValue(value: String?): BackupOrigin? = entries.firstOrNull { it.value == value }
    }
}

enum class BackupTrigger(val value: String) {
    MANUAL("manual"),

    PRE_FLASH("pre_flash");

    companion object {
        fun fromValue(value: String?): BackupTrigger? = entries.firstOrNull { it.value == value }
    }
}

enum class BackupFormatError {
    MALFORMED,

    UNSUPPORTED_SCHEMA,

    UNSUPPORTED_VERSION,

    EMPTY,

    INVALID_FIELD,
}

class BackupFormatException(
    val error: BackupFormatError,
    message: String,
    cause: Throwable? = null,
) : IllegalArgumentException(message, cause)

data class BackupEntry(
    val id: String,
    val kind: BackupKind,
    val moduleId: String? = null,
    val displayName: String,
    val versionName: String = "",
    val versionCode: Int = 0,
    val sizeBytes: Long = 0,
    val sha256: String = "",
    val createdAtEpochMs: Long = 0,
    val source: BackupOrigin = BackupOrigin.EXPORTED,
    val relativePath: String = "",
    val marker: String = "",
)

data class BackupArtifact(
    val kind: BackupKind,
    val moduleId: String?,
    val fileName: String,
    val metaFileName: String?,
    val sha256: String,
    val metaJson: String?,
    val bytes: ByteArray? = null,
    val file: File? = null,
) {
    init {
        require((bytes != null) != (file != null)) {
            "exactly one of bytes or file must be provided"
        }
    }

    val content: BackupContent
        get() = bytes?.let { BackupContent.Bytes(it) }
            ?: BackupContent.FileRef(requireNotNull(file))
}

data class RemoteEntry(
    val relativePath: String,
    val sizeBytes: Long,
    val sha256: String? = null,
    val lastModifiedEpochMs: Long? = null,
)

internal fun <T> parseBackupDocument(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: BackupFormatException) {
    Result.failure(e)
} catch (e: Exception) {
    Result.failure(
        BackupFormatException(
            BackupFormatError.MALFORMED,
            e.message ?: "malformed backup document",
            e,
        ),
    )
}
