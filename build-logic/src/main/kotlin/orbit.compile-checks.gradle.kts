// Compile-time rule checks (Kotlin compiler plugin, see build-logic/compile-checks). orbit.kmp.library applies
// this, so every library module gets the core; conventions add rule sets (orbit.compose adds "compose").
apply<com.jassycliq.orbit.buildlogic.CompileChecksGradlePlugin>()
