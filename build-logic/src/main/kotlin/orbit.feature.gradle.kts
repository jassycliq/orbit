import org.gradle.api.artifacts.VersionCatalogsExtension

// Umbrella for :feature:* modules: KMP + Compose + Metro/Circuit, the adaptive layouts, and the core
// modules every screen uses. Data deps are declared per feature (api modules only, never impl).
plugins {
    id("orbit.kmp.library")
    id("orbit.compose")
    id("orbit.metro")
}

val libs = the<VersionCatalogsExtension>().named("libs")

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":core:model"))
        implementation(project(":core:designsystem"))
        implementation(project(":core:navigation"))
        implementation(project(":core:coroutines"))
        implementation(libs.findLibrary("kotlinx-coroutinesCore").get())
        implementation(libs.findLibrary("material3-adaptive").get())
        implementation(libs.findLibrary("material3-adaptive-layout").get())
        implementation(libs.findLibrary("material3-adaptive-navigation").get())
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.findLibrary("kotlinx-coroutinesTest").get())
        implementation(libs.findLibrary("circuit-test").get())
    }
}

// Keeps the module graph flat so a change in one feature never recompiles another: a feature sees core
// modules, data api modules and other features' :screen modules, never another feature's implementation, a
// data impl or the composition root. Fails at configuration time with the offending edge.
val owner = path
configurations.configureEach {
    dependencies.withType<ProjectDependency>().configureEach {
        val target = this.path
        val allowed = target == owner ||
            target.startsWith(":core:") ||
            (target.startsWith(":data:") && target.endsWith(":api")) ||
            (target.startsWith(":feature:") && target.endsWith(":screen"))
        check(allowed) {
            "$owner must not depend on $target. Features may depend on :core:*, :data:*:api and " +
                "other features' :screen modules only (see CLAUDE.md)."
        }
    }
}
