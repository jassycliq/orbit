import dev.zacsweers.metro.gradle.DiagnosticSeverity
import dev.zacsweers.metro.gradle.ExperimentalMetroGradleApi
import org.gradle.api.artifacts.VersionCatalogsExtension

// The composition root: the one module that sees every other, because Metro merges AppScope contributions
// from the graph's compile classpath. Instead of a hand-kept list, it depends on every module that can
// contribute: each :feature:* and :data:* module except :api and :screen ones (those hold types only, and
// come in transitively) and :testing ones (stand-ins for tests, which must never reach the app). A new feature or
// data impl joins the graph by existing; nothing to edit here.
plugins {
    id("orbit.kmp.library")
    id("dev.zacsweers.metro")
}

val libs = the<VersionCatalogsExtension>().named("libs")

// Core modules that contribute bindings or own app-scoped singletons (rather than only types) are listed by name.
val coreContributors = setOf(":core:coroutines", ":core:media", ":core:mediacache")

val contributors = rootProject.subprojects
    .filter { it.path.startsWith(":feature:") || it.path.startsWith(":data:") || it.path in coreContributors }
    .filterNot { it.path.endsWith(":api") || it.path.endsWith(":screen") || it.path.endsWith(":testing") }
    // Folders like :data:settings are only parents of api/impl modules.
    .filter { it.projectDir.resolve("build.gradle.kts").isFile }
    .map { it.path }
    .sorted()

kotlin {
    sourceSets.commonMain.dependencies {
        contributors.forEach { implementation(project(it)) }
        // The graph implements Circuit's factory multibindings, so their types must resolve here.
        implementation(libs.findLibrary("circuit-runtime").get())
        implementation(libs.findLibrary("circuit-foundation").get())
        // The graph takes an AndroidX Tracer, which Metro's runtime tracing needs (see metro {} below).
        implementation(libs.findLibrary("androidx-tracing").get())
    }
}

// Safety net for the rule above: fails the build if a contribution is only reachable through some module's
// implementation dependencies, where the graph can't see it and would silently drop it.
@OptIn(ExperimentalMetroGradleApi::class)
metro {
    hiddenDependencies {
        checkOnCompile.set(true)
    }
    // Profiling builds only (-Porbit.metroTracing=true, plus the app shell's trace driver): each binding the
    // graph creates becomes an AndroidX trace section, so startup traces show what the graph costs. Off in
    // normal debug and release builds, where the graph's Tracer input is just the no-op global one.
    val tracing = providers.gradleProperty("orbit.metroTracing").map(String::toBoolean).orElse(false)
    enableRuntimeTracing.set(tracing)
    // With tracing off nothing reads that Tracer, and Metro would warn about it on every build.
    unusedGraphInputsSeverity.set(tracing.map { if (it) DiagnosticSeverity.WARN else DiagnosticSeverity.NONE })
}
