package me.bmax.apatch.data.themestore

private const val STORE_HTTP_HOST = "folk.mysqil.com"

fun normalizeStoreUrl(url: String): String {
    val trimmed = url.trim()
    if (!trimmed.startsWith("http://", ignoreCase = true)) return trimmed
    val authority = trimmed.substring(7).substringBefore('/').substringBefore('?').substringBefore('#')
    val host = authority.substringAfter('@').substringBefore(':')
    return if (host.equals(STORE_HTTP_HOST, ignoreCase = true) ||
        host.endsWith(".$STORE_HTTP_HOST", ignoreCase = true)
    ) {
        "https://" + trimmed.substring(7)
    } else {
        trimmed
    }
}

data class RemoteTheme(
    val id: String,
    val name: String,
    val author: String,
    val description: String,
    val version: String,
    val previewUrl: String,
    val downloadUrl: String,
    val type: String,
    val source: String,
)

data class LocalTheme(
    val id: String,
    val name: String,
    val author: String,
    val description: String,
    val version: String,
    val previewUrl: String,
    val downloadUrl: String,
    val type: String,
    val source: String,
    val localPath: String,
    val previewImagePath: String,
    val downloadProgress: Float = 1f,
    val isDownloading: Boolean = false,
    val downloadStatus: DownloadStatus = DownloadStatus.COMPLETED,
)

data class DownloadProgress(
    val themeId: String,
    val fileProgress: Float,
    val imageProgress: Float,
    val overallProgress: Float,
    val status: DownloadStatus,
    val errorMessage: String? = null,
)

enum class DownloadStatus {
    PENDING,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    RETRYING,
}
