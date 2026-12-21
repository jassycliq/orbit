// Material 3 Expressive theme, adaptive window info, and the shared Orbit components (swipe actions,
// vote controls, comment thread rails, remote images).
plugins {
    id("orbit.compose")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":core:model"))
        api(libs.material3.adaptive)
        api(libs.coil.compose)
    }
}
