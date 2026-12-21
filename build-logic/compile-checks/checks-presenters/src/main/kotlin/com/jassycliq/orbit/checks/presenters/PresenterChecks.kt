package com.jassycliq.orbit.checks.presenters

import com.jassycliq.orbit.checks.CompileCheck
import com.jassycliq.orbit.checks.CompileCheckSet

/** Rules for Circuit presenters. orbit.feature puts this rule set on every feature module. */
class PresenterChecks : CompileCheckSet {
    override val checks: List<CompileCheck> = listOf(
        PresenterRetainedState,
    )
}
