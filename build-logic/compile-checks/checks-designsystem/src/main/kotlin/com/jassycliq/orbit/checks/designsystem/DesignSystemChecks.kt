package com.jassycliq.orbit.checks.designsystem

import com.jassycliq.orbit.checks.CompileCheck
import com.jassycliq.orbit.checks.CompileCheckSet

/** Rules for using :core:designsystem. orbit.compose puts this rule set on the compile of UI modules. */
class DesignSystemChecks : CompileCheckSet {
    override val checks: List<CompileCheck> = listOf(
        RawDesignSystemImports,
    )
}
