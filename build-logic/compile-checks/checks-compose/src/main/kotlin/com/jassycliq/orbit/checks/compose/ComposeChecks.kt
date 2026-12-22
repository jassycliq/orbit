package com.jassycliq.orbit.checks.compose

import com.jassycliq.orbit.checks.CompileCheck
import com.jassycliq.orbit.checks.CompileCheckSet

/** Rules for Compose UI code. orbit.compose (and the app shells) put this rule set on the compile. */
class ComposeChecks : CompileCheckSet {
    override val checks: List<CompileCheck> = listOf(
        OneLineSlotLambda,
        PointerInputLambdaKey,
        RawFlightState,
    )
}
