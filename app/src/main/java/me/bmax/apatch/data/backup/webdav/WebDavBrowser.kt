package me.bmax.apatch.data.backup.webdav

import java.io.IOException
import me.bmax.apatch.data.backup.backupResult
import me.bmax.apatch.data.backup.WebDavPaths

data class WebDavEntry(
    val name: String,
    val relativePath: String,
    val isCollection: Boolean,
    val sizeBytes: Long,
    val lastModifiedEpochMs: Long?,
)

class WebDavBrowser(
    private val transport: WebDavTransport,
    private val baseUrl: String,
) {

    private val basePath: String = WebDavHref.toPath(baseUrl)

    fun resolve(relativePath: String): String = WebDavPaths.joinBase(baseUrl, relativePath)

    suspend fun list(path: String): Result<List<WebDavEntry>> = backupResult {
        val response = transport.propfind(resolve(path), depth = 1)
        if (response.code == 404 || response.code == 409) return@backupResult emptyList()
        if (!response.isSuccessful) {
            throw IOException("PROPFIND $path failed: HTTP ${response.code}")
        }
        val xml = response.body ?: return@backupResult emptyList()
        val prefix = path.trim('/')
        WebDavMultiStatus.parse(xml.inputStream())
            .mapNotNull { resource -> toEntry(resource, prefix) }
            .sortedWith(compareByDescending<WebDavEntry> { it.isCollection }.thenBy { it.name.lowercase() })
    }

    suspend fun read(relativePath: String, maxBytes: Long? = null): Result<ByteArray> = backupResult {
        val response = transport.get(resolve(relativePath), maxBytes)
        if (!response.isSuccessful) {
            throw IOException("GET $relativePath failed: HTTP ${response.code}")
        }
        response.body ?: ByteArray(0)
    }

    suspend fun downloadTo(relativePath: String, target: java.io.File): Result<Unit> = backupResult {
        val response = transport.getToFile(resolve(relativePath), target)
        if (!response.isSuccessful) {
            target.delete()
            throw IOException("GET $relativePath failed: HTTP ${response.code}")
        }
    }

    suspend fun delete(relativePath: String): Result<Unit> = backupResult {
        val response = transport.delete(resolve(relativePath))
        if (!response.isSuccessful && response.code != 404) {
            throw IOException("DELETE $relativePath failed: HTTP ${response.code}")
        }
    }

    private fun toEntry(resource: WebDavResource, prefix: String): WebDavEntry? {
        val relativePath = WebDavHref.relativize(basePath, resource.href)?.trim('/') ?: return null
        if (relativePath.isEmpty() || relativePath == prefix) return null
        if (prefix.isNotEmpty() && !relativePath.startsWith("$prefix/")) return null
        val name = relativePath.substringAfterLast('/')
        if (name.isEmpty()) return null
        return WebDavEntry(
            name = name,
            relativePath = relativePath,
            isCollection = resource.isCollection,
            sizeBytes = resource.contentLength,
            lastModifiedEpochMs = resource.lastModifiedEpochMs,
        )
    }
}
