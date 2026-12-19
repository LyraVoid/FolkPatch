package me.bmax.apatch.data.security

import java.util.Collections

/** The master switch gates every target; a listed target is confirmed only while it is on. */
@ConsistentCopyVisibility
data class SecurityConfig private constructor(
    val enabled: Boolean,
    val protectedTargets: Set<SecurityTarget>,
) {
    fun isProtected(target: SecurityTarget): Boolean = enabled && target in protectedTargets

    fun withEnabled(enabled: Boolean): SecurityConfig = create(enabled, protectedTargets)

    fun withTarget(target: SecurityTarget, protected: Boolean): SecurityConfig = create(
        enabled,
        if (protected) protectedTargets + target else protectedTargets - target,
    )

    companion object {
        fun create(
            enabled: Boolean = false,
            protectedTargets: Set<SecurityTarget> = emptySet(),
        ): SecurityConfig =
            SecurityConfig(enabled, Collections.unmodifiableSet(LinkedHashSet(protectedTargets)))
    }
}
