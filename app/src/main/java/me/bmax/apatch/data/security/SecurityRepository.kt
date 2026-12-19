package me.bmax.apatch.data.security

import kotlinx.coroutines.flow.StateFlow

data class SecurityState(
    val loaded: Boolean = false,
    val config: SecurityConfig = SecurityConfig.create(),
    val storageError: Boolean = false,
    val revision: Long = 0,
)

interface SecurityRepository {
    val state: StateFlow<SecurityState>
    suspend fun initialize()
    suspend fun updateConfig(config: SecurityConfig): Boolean
}
