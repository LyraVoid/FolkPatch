package me.bmax.apatch.data.backup

object WebDavPaths {

    fun joinBase(base: String, sub: String): String {
        val normalizedBase = base.trim()
        val normalizedSub = sub.trim().trimStart('/')
        if (normalizedBase.isEmpty()) return normalizedSub
        return normalizedBase.trimEnd('/') + "/" + normalizedSub
    }

    fun parentDirs(path: String): List<String> {
        val parts = path.trim().trim('/').split('/').filter { it.isNotEmpty() }
        val directories = ArrayList<String>(parts.size)
        val current = StringBuilder()
        for (part in parts) {
            if (current.isNotEmpty()) current.append('/')
            current.append(part)
            directories += current.toString()
        }
        return directories
    }
}
