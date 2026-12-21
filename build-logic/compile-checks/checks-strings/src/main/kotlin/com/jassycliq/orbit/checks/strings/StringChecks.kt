package com.jassycliq.orbit.checks.strings

import com.jassycliq.orbit.checks.CompileCheck
import com.jassycliq.orbit.checks.CompileCheckSet

/** Rules for user-facing text. orbit.compose puts this rule set on the compile of UI modules. */
class StringChecks : CompileCheckSet {
    override val checks: List<CompileCheck> = listOf(
        HardCodedUiText,
    )
}
