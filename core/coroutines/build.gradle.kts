// Coroutine infrastructure from DI: dispatchers, the app-lifetime scope, presenter scopes and the shared
// exception handler, so features never build their own scopes or wrap calls in try/catch. Uses only the
// Compose runtime and Circuit's retained state (no UI, no resources), so it adds no Android resource processing.
plugins {
    id("orbit.kmp.library")
    id("dev.zacsweers.metro")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(libs.kotlinx.coroutinesCore)
        implementation(libs.compose.runtime)
        // rememberRetained, so LaunchedRetainedEffect remembers what it already ran while a screen is off screen.
        implementation(libs.circuit.retained)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlinx.coroutinesTest)
        implementation(libs.circuit.test)
    }
}
