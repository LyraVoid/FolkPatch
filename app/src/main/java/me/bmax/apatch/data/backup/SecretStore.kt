package me.bmax.apatch.data.backup

const val WEBDAV_PASSWORD_SECRET_KEY = "webdav_password"

interface SecretStore {
    fun put(key: String, value: String)
    fun get(key: String): String?
    fun remove(key: String)

    fun has(key: String): Boolean = get(key) != null
}
