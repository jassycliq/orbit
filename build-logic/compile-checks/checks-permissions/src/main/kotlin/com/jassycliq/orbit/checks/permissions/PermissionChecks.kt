package com.jassycliq.orbit.checks.permissions

import com.jassycliq.orbit.checks.CompileCheck
import com.jassycliq.orbit.checks.CompileCheckSet

/**
 * Rules for Orbit's permissions framework (:core:permissions). orbit.kmp.library puts this rule set on every
 * library module; :data:permissions:impl turns `permission-apis` off, being the one place allowed to call them.
 */
class PermissionChecks : CompileCheckSet {
    override val checks: List<CompileCheck> = listOf(
        UndeclaredPermission,
        PlatformPermissionApis,
    )
}
