package com.jassycliq.orbit.buildlogic

/**
 * Which project may depend on which, for the whole build. Keeps the graph flat so a change in one module only
 * recompiles the modules that really use it, and so no module other than the app root collects many features
 * (a catch-all module recompiles, and re-runs its tests, on every feature change).
 *
 *  - `:shared` is the one composition root: it may depend on anything except the app shells.
 *  - `:androidApp` / `:desktopApp` are thin shells over `:shared`.
 *  - `:baselineprofile` drives the installed `:androidApp` APK to record its baseline and startup profiles, and
 *    `:androidApp` reads the profile files back from it. Neither side compiles against the other's code.
 *  - `:core:*` depends on `:core:*` only; `:data:platform` on `:core:*`.
 *  - `:data:x:api` on `:core:*` and other `:data:*:api`; `:data:x:impl` also on `:data:platform`.
 *  - `:feature:x:screen` on `:core:*` only (every navigating feature compiles against it).
 *  - `:feature:x` and any other module on `:core:*`, `:data:*:api` and `:feature:*:screen`. So a new
 *    test/tooling module can't reach feature or data implementations: tests belong in the module they cover.
 */
object ModuleGraph {
    const val ROOT = ":shared"
    const val PROFILES = ":baselineprofile"
    private val appShells = setOf(":androidApp", ":desktopApp")

    /** Null when [owner] may depend on [target], otherwise why not. */
    fun violation(owner: String, target: String): String? {
        if (owner == target) return null
        val allowed = when {
            owner == ROOT -> target !in appShells
            owner == ":androidApp" && target == PROFILES -> true
            owner == PROFILES -> target == ":androidApp"
            owner in appShells -> target == ROOT || target.isCore()
            owner.isCore() -> target.isCore()
            owner == ":data:platform" -> target.isCore()
            owner.isDataApi() -> target.isCore() || target.isDataApi()
            owner.isDataImpl() -> target.isCore() || target.isDataApi() || target == ":data:platform"
            owner.isScreen() -> target.isCore()
            else -> target.isCore() || target.isDataApi() || target.isScreen()
        }
        return if (allowed) null else "$owner must not depend on $target: ${rule(owner)} (see ModuleGraph and CLAUDE.md)."
    }

    private fun rule(owner: String): String = when {
        owner in appShells -> "app shells depend on $ROOT and :core:* only (:androidApp also on $PROFILES)"
        owner == PROFILES -> "$PROFILES only targets :androidApp; it drives the APK and never sees module code"
        owner.isCore() -> ":core:* modules may depend on :core:* only"
        owner == ":data:platform" -> ":data:platform may depend on :core:* only"
        owner.isDataApi() -> ":data:*:api modules may depend on :core:* and :data:*:api only"
        owner.isDataImpl() -> ":data:*:impl modules may depend on :core:*, :data:*:api and :data:platform only"
        owner.isScreen() -> ":screen modules may depend on :core:* modules only"
        owner.startsWith(":feature:") ->
            "features may depend on :core:*, :data:*:api and other features' :screen modules only"
        else -> "only $ROOT may depend on feature or data implementations; put tests in the module they " +
            "cover (orbit.screenshots) instead of a module that collects features"
    }

    private fun String.isCore() = startsWith(":core:")
    private fun String.isDataApi() = startsWith(":data:") && endsWith(":api")
    private fun String.isDataImpl() = startsWith(":data:") && endsWith(":impl")
    private fun String.isScreen() = startsWith(":feature:") && endsWith(":screen")
}
