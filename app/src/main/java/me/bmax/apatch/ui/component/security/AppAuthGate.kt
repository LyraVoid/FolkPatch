package me.bmax.apatch.ui.component.security

import me.bmax.apatch.data.security.SecurityTarget

object AppAuthGate {
    @Volatile
    private var authenticator: AppAuthenticator? = null

    fun attach(authenticator: AppAuthenticator?) {
        this.authenticator = authenticator
    }

    suspend fun require(target: SecurityTarget): Boolean = authenticator?.require(target) ?: true
}
