package me.bmax.apatch.data.themestore

object ThemeStoreMode {
    const val UNSET = ""
    const val BUILTIN = "builtin"
    const val COMPAT = "compat"

    fun normalize(mode: String?): String = if (mode == COMPAT) COMPAT else BUILTIN

    fun isCompat(mode: String?): Boolean = mode == COMPAT
}
