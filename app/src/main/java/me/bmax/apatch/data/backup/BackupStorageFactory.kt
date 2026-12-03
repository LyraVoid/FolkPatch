package me.bmax.apatch.data.backup

import me.bmax.apatch.apApp
import me.bmax.apatch.data.backup.webdav.OkHttpWebDavTransport
import me.bmax.apatch.data.backup.webdav.WebDavBackupStorage

internal fun webDavBackupStorage(
    secrets: SecretStore,
    url: String,
    username: String,
    path: String,
): WebDavBackupStorage? {
    val baseUrl = url.trim().takeIf { it.isNotEmpty() } ?: return null
    val transport = OkHttpWebDavTransport(
        apApp.okhttpClient,
        username,
        secrets.get(WEBDAV_PASSWORD_SECRET_KEY).orEmpty(),
    )
    return WebDavBackupStorage(transport, WebDavPaths.joinBase(baseUrl, path))
}
