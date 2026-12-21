package com.jassycliq.orbit.checks

import com.jassycliq.orbit.checks.rules.OneLineSlotLambda

/** Every rule the plugin knows. Each runs in every module that applies `orbit.compile-checks` unless disabled. */
object CompileChecks {
    val all: List<CompileCheck> = listOf(
        OneLineSlotLambda,
    )
}
