import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Composition root: the Metro AppGraph (aggregates every module's @ContributesBinding/@CircuitInject
// contributions), app-wide infrastructure, the root composable and the Circuit nav host.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.metro)
}

kotlin {
    jvm()

    android {
        namespace = "com.jassycliq.orbit.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions { jvmTarget = JvmTarget.JVM_11 }
        androidResources { enable = true }
    }

    sourceSets {
        all {
            languageSettings.optIn("androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi")
        }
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
            implementation(projects.data.reddit.api)
            implementation(projects.data.reddit.impl)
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
