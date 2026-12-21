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

// Presenter state survives the screen sitting in the back stack: the "presenters" rule set fails the compile on
// plain remember'd mutable state, collectAsState(initial) and produceState in *Presenter.kt files.
extensions.configure<com.jassycliq.orbit.buildlogic.CompileChecksExtension> { ruleSet("presenters") }
