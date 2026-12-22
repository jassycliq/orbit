// The app's root UI: OrbitApp (theme, window info, app-wide locals) around the Circuit nav host, and the
// Circuit instance built from every feature's contributed factories. Platform entry points reach it through
// the app graph in :shared; nothing else depends on it.
plugins {
    id("orbit.feature")
    id("orbit.screenshots")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":core:media"))
        // The image loader's disk cache, sized by the media cache setting.
        implementation(project(":core:mediacache"))
        implementation(project(":core:permissions"))
        implementation(project(":data:settings:api"))
        // Which account is in use: presenters start again when it changes.
        implementation(project(":data:source:api"))
        implementation(project(":data:diagnostics:api"))
        implementation(project(":data:update:api"))
        implementation(project(":data:applock:api"))
        implementation(project(":feature:home:screen"))
        implementation(project(":feature:media:screen"))
        implementation(libs.circuitx.gestureNavigation)
        implementation(libs.circuit.sharedelements)
        implementation(libs.coil.compose)
        // Coil finds its network fetcher through a service loader, so it only has to be on the classpath.
        implementation(libs.coil.networkKtor)
    }
}
