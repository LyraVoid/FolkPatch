package me.bmax.apatch.data.backup.local

object LocalBackupLayout {

    const val ROOT_DIR_NAME = "FolkPatch"

    const val MEDIA_RELATIVE_ROOT = "Download/$ROOT_DIR_NAME"

    fun displayName(relativePath: String): String = relativePath.substringAfterLast('/')

    fun mediaRelativeDir(relativePath: String): String {
        val dir = relativePath.trim('/').substringBeforeLast('/', "")
        val base = if (dir.isEmpty()) MEDIA_RELATIVE_ROOT else "$MEDIA_RELATIVE_ROOT/$dir"
        return "$base/"
    }

    fun toRelativePath(mediaRelativePath: String, displayName: String): String? {
        val normalized = mediaRelativePath.trim().trim('/')
        val root = MEDIA_RELATIVE_ROOT
        if (normalized != root && !normalized.startsWith("$root/")) return null
        val remainder = if (normalized == root) "" else normalized.removePrefix("$root/")
        return if (remainder.isEmpty()) displayName else "$remainder/$displayName"
    }
}
