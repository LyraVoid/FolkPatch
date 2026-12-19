package me.bmax.apatch.util

import me.bmax.apatch.APApplication
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object GithubMirror {
    private const val PREF_KEY = "github_mirror"

    val PREFIXES: List<String> = listOf(
        "https://gh-proxy.com/",
        "https://hk.gh-proxy.com/",
    )

    private val GITHUB_HOSTS = setOf("github.com", "raw.githubusercontent.com")

    fun wrap(prefix: String, url: String): String? {
        val parsed = url.toHttpUrlOrNull() ?: return null
        if (parsed.scheme != "https") return null
        if (parsed.host.lowercase() !in GITHUB_HOSTS) return null
        return prefix.trimEnd('/') + "/" + url
    }

    fun mirrorOrOriginal(url: String): String {
        if (!APApplication.sharedPreferences.getBoolean(PREF_KEY, false)) return url
        val prefix = PREFIXES.firstOrNull() ?: return url
        return wrap(prefix, url) ?: url
    }
}
