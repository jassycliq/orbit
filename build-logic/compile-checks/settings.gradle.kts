// Compile-time checks for Orbit: a Kotlin compiler plugin whose FIR checkers fail the compile on code that
// breaks the repo's rules, plus one module per rule set. Included from the root build so modules resolve it by project substitution.
dependencyResolutionManagement {
    repositories { mavenCentral() }
    versionCatalogs { create("libs") { from(files("../../gradle/libs.versions.toml")) } }
}
pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "compile-checks"

// The plugin itself: rule plumbing, loaded into every Kotlin compilation by orbit.compile-checks.
include(":checks-core")
// Rule sets, one module each; conventions add them to the modules they apply to (orbit.compose adds Compose).
include(":checks-compose")
// Hard-coded UI text (orbit.compose).
include(":checks-strings")
// Self-made coroutine scopes and dispatchers (orbit.kmp.library).
include(":checks-coroutines")
// Raw Material components that have a design-system wrapper (orbit.compose).
include(":checks-designsystem")
// Permissions declared by the module that uses them, and only used through the framework (orbit.kmp.library).
include(":checks-permissions")
// Presenter state that a screen loses while it sits in the back stack (orbit.feature).
include(":checks-presenters")
