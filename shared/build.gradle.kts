// Composition root: just the Metro AppGraph. orbit.app-root adds every module that contributes to AppScope
// (features, data impls, platform infra), so a new module joins the graph without an edit here.
plugins {
    id("orbit.app-root")
}

kotlin {
    sourceSets.commonMain.dependencies {
        // Types the platform entry points touch through the graph's factory and accessors.
        api(projects.data.platform)
        api(projects.data.auth.api)
        api(projects.core.navigation)
        api(projects.feature.app)
    }
    sourceSets.jvmTest.dependencies {
        implementation(projects.feature.post.screen)
    }
}
