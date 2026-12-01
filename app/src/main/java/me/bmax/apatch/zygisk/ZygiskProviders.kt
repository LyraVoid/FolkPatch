package me.bmax.apatch.zygisk

/** Module IDs recognized as Zygisk provider packages rather than ordinary API consumers. */
object ZygiskProviders {
    val ids = listOf(
        "zygisksu",
        "zygisknext",
        "rezygisk",
        "neozygisk",
        "shirokozygisk",
        "onyxzygisk",
        "yukizygisk",
        "brezygisk",
    )

    fun contains(id: String) = id.lowercase() in ids
}
