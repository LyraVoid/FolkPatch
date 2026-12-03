package me.bmax.apatch.data.backup

object BackupPaths {

    internal const val MODULES_DIR = "modules"
    internal const val ALLOWLIST_DIR = "allowlist"
    internal const val BOOT_DIR = "boot"

    const val META_SUFFIX = ".meta.json"

    private val BOOT_MARKERS = listOf(BOOT_MARKER_STOCK, BOOT_MARKER_PATCHED, BOOT_MARKER_CURRENT)

    private val MODULE_MARKERS = listOf(MODULE_MARKER_INSTALLER, MODULE_MARKER_SNAPSHOT)

    fun isMeta(relativePath: String): Boolean = relativePath.endsWith(META_SUFFIX)

    fun metaPathOf(relativePath: String): String? {
        val directory = relativePath.substringBeforeLast('/', "")
        val fileName = relativePath.substringAfterLast('/')
        val metaName = when {
            fileName.endsWith(".img") -> fileName.removeSuffix(".img") + META_SUFFIX
            fileName.endsWith(".zip") -> fileName.removeSuffix(".zip") + META_SUFFIX
            else -> return null
        }
        return if (directory.isEmpty()) metaName else "$directory/$metaName"
    }

    fun parse(
        relativePath: String,
        sizeBytes: Long = 0,
        sha256: String = "",
        createdAtEpochMs: Long = 0,
    ): BackupEntry? {
        if (isMeta(relativePath)) return null
        val segments = relativePath.split('/').filter { it.isNotEmpty() }
        if (segments.size < 2) return null
        val fileName = segments.last()
        return when (segments.first()) {
            MODULES_DIR -> {
                if (segments.size < 3) return null
                val moduleId = segments[1]
                val marker = moduleMarkerOf(moduleId, fileName).orEmpty()
                BackupEntry(
                    id = moduleId,
                    kind = BackupKind.MODULE,
                    moduleId = moduleId,
                    displayName = moduleId,
                    sizeBytes = sizeBytes,
                    sha256 = sha256,
                    createdAtEpochMs = createdAtEpochMs,
                    source = if (marker == MODULE_MARKER_INSTALLER) {
                        BackupOrigin.ARCHIVED_INSTALLER
                    } else {
                        BackupOrigin.SNAPSHOT
                    },
                    marker = marker,
                    relativePath = relativePath,
                )
            }

            ALLOWLIST_DIR -> BackupEntry(
                id = fileName,
                kind = BackupKind.ALLOWLIST,
                displayName = fileName,
                sizeBytes = sizeBytes,
                sha256 = sha256,
                createdAtEpochMs = createdAtEpochMs,
                source = BackupOrigin.EXPORTED,
                relativePath = relativePath,
            )

            BOOT_DIR -> {
                val name = bootImageParts(fileName) ?: return null
                BackupEntry(
                    id = name.partition,
                    kind = BackupKind.BOOT,
                    displayName = name.partition,
                    sizeBytes = sizeBytes,
                    sha256 = sha256,
                    createdAtEpochMs = createdAtEpochMs,
                    source = BackupOrigin.EXPORTED,
                    marker = name.marker,
                    relativePath = relativePath,
                )
            }

            else -> null
        }
    }

    private val PARTITION = Regex("^[a-z][a-z0-9_]*$")

    data class BootImageName(val partition: String, val marker: String, val sha1: String)

    fun bootImageParts(fileName: String): BootImageName? {
        val stem = fileName.removeSuffix(".img")
        for (marker in BOOT_MARKERS) {
            val token = "-$marker-"
            val index = stem.indexOf(token)
            if (index <= 0) continue
            val partition = stem.substring(0, index)
            if (!PARTITION.matches(partition)) continue
            return BootImageName(
                partition = partition,
                marker = marker,
                sha1 = stem.substring(index + token.length),
            )
        }
        return null
    }

    fun partitionOf(fileName: String): String? = bootImageParts(fileName)?.partition

    fun markerOf(fileName: String): String? = bootImageParts(fileName)?.marker

    fun bootSha1Of(fileName: String): String? = bootImageParts(fileName)?.sha1

    fun moduleMarkerOf(moduleId: String, fileName: String): String? {
        val rest = fileName.removePrefix("${sanitizeSegment(moduleId)}-")
        if (rest == fileName) return null
        return MODULE_MARKERS.firstOrNull { rest.startsWith("$it-") }
    }
}
