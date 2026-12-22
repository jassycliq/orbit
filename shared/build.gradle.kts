// Composition root: just the Metro AppGraph. orbit.app-root adds every module that contributes to AppScope
// (features, data impls, platform infra), so a new module joins the graph without an edit here.
plugins {
    id("orbit.app-root")
    id("orbit.screenshots")
}

kotlin {
    sourceSets.commonMain.dependencies {
        // Types the platform entry points touch through the graph's factory and accessors.
        api(projects.data.platform)
        api(projects.data.auth.api)
        api(projects.core.navigation)
        api(projects.feature.app)
    }
    // Screenshots of shared element flights between features (feed -> post, feed -> viewer, two-pane). They
    // cross feature boundaries, so they live here, in the one module that sees every feature.
    sourceSets.getByName("androidHostTest").dependencies {
        implementation(projects.core.media)
        implementation(projects.feature.feed)
        implementation(libs.androidx.activity.compose)
        implementation(projects.feature.post)
        implementation(projects.feature.media)
        implementation(projects.feature.post.screen)
        implementation(projects.feature.media.screen)
        implementation(projects.data.settings.api)
        implementation(libs.circuit.foundation)
        implementation(libs.circuit.sharedelements)
        implementation(libs.androidx.compose.uiTestJunit4)
        implementation(libs.androidx.compose.uiTestManifest)
    }
    sourceSets.jvmTest.dependencies {
        implementation(projects.feature.post.screen)
        implementation(projects.feature.inbox.screen)
        implementation(projects.feature.account.screen)
    }
}
