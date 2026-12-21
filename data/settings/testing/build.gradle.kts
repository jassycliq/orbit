// In-memory stand-ins for :data:settings:api, for other modules' tests. Only test source sets may depend on this
// (ModuleGraph), and orbit.app-root leaves it out, so its bindings never reach the app's graph.
plugins {
    id("orbit.kmp.library")
    id("dev.zacsweers.metro")
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(project(":data:settings:api"))
    }
}
