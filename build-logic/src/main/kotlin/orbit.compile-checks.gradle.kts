// Compile-time rule checks (Kotlin compiler plugin, see build-logic/compile-checks). orbit.kmp.library applies
// this, so every library module gets it; app shells apply it directly.
apply<com.jassycliq.orbit.buildlogic.CompileChecksGradlePlugin>()
