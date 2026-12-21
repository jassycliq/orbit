package com.jassycliq.orbit.checks.coroutines

import com.jassycliq.orbit.checks.CompileCheck
import com.jassycliq.orbit.checks.CompileCheckSet

/** Rules for coroutine plumbing. orbit.kmp.library puts this rule set on every library module but :core:coroutines. */
class CoroutineChecks : CompileCheckSet {
    override val checks: List<CompileCheck> = listOf(
        AdHocCoroutineScopes,
    )
}
