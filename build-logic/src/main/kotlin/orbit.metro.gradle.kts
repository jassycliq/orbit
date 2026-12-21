import dev.zacsweers.metro.gradle.ExperimentalMetroGradleApi
import org.gradle.api.artifacts.VersionCatalogsExtension

// Metro DI + its Circuit codegen: @CircuitInject presenters/UIs self-register into the AppGraph's
// Set<Presenter.Factory> / Set<Ui.Factory> multibindings. No KSP.
plugins {
    id("orbit.kmp.library")
    id("dev.zacsweers.metro")
}

val libs = the<VersionCatalogsExtension>().named("libs")

@OptIn(ExperimentalMetroGradleApi::class)
metro {
    enableCircuitCodegen.set(true)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(libs.findLibrary("circuit-foundation").get())
        implementation(libs.findLibrary("circuit-runtime").get())
        implementation(libs.findLibrary("circuit-codegenAnnotations").get())
    }
}
