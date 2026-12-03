package me.bmax.apatch.data.backup

object DuplicatePolicy {

    fun isDuplicate(
        existingByPath: Map<String, String?>,
        relativePath: String,
        sha256: String,
    ): Boolean {
        if (sha256.isBlank()) return false
        val samePathHash = existingByPath[relativePath]
        if (samePathHash != null) return samePathHash.equals(sha256, ignoreCase = true)
        // The store is content-addressed: the same image under another path is still a duplicate.
        return existingByPath.values.any { it != null && it.equals(sha256, ignoreCase = true) }
    }
}
