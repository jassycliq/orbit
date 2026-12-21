// Composition root: the Metro AppGraph (aggregates every module's @ContributesBinding/@CircuitInject
// contributions), app-wide infrastructure, the root composable and the Circuit nav host.
// Same Android/JVM targets, opt-ins and resource rules as every other module via orbit.compose.
plugins {
    id("orbit.compose")
    id("dev.zacsweers.metro")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.data.platform)
            api(projects.data.auth.api)
            implementation(projects.core.model)
            implementation(projects.core.designsystem)
            implementation(projects.core.navigation)
            implementation(projects.core.media)
            implementation(projects.feature.media.screen)
            implementation(projects.data.settings.api)
            implementation(projects.data.settings.impl)
            implementation(projects.data.auth.impl)
            implementation(projects.data.source.api)
            implementation(projects.data.source.impl)
            implementation(projects.data.reddit.impl)
            implementation(projects.data.lemmy.impl)
            implementation(projects.data.imgur.impl)
            implementation(projects.data.media.impl)
            // Every feature: their @CircuitInject factories land in the graph's Set multibindings.
            implementation(projects.feature.home)
            implementation(projects.feature.home.screen)
            implementation(projects.feature.feed)
            implementation(projects.feature.post)
            implementation(projects.feature.composer)
            implementation(projects.feature.media)
            implementation(projects.feature.inbox)
            implementation(projects.feature.search)
            implementation(projects.feature.account)
            implementation(projects.feature.profile)
            implementation(projects.feature.settings)
            // The Android deep-link entry point picks its root screen with screenForLink().
            api(projects.feature.link)

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.material3.adaptive)
            implementation(libs.circuit.foundation)
            implementation(libs.circuitx.gestureNavigation)
            implementation(libs.coil.compose)
            implementation(libs.coil.networkKtor)
            implementation(libs.kotlinx.coroutinesCore)
            implementation(libs.kotlinx.serializationJson)
        }
    }
}
