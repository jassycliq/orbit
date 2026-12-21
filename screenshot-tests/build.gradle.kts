// Roborazzi screenshot tests for the feature UIs. Each test renders a screen's `<Name>Ui` composable from a
// hand-built State with Robolectric (native graphics, so no emulator) and compares it with the golden PNGs
// checked in under src/test/screenshots.
//
//   ./gradlew :screenshot-tests:verifyRoborazziDebug   # what CI runs: fails when a screen changed
//   ./gradlew :screenshot-tests:recordRoborazziDebug   # accept the change: rewrites the goldens
//   ./gradlew :screenshot-tests:compareRoborazziDebug  # writes *_compare.png diffs without failing
//
// A plain Android library (not KMP) because Roborazzi's Gradle tasks hook Android unit-test variants.
// Test-only module: it may depend on feature impls, but nothing depends on it.
plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.jassycliq.orbit.screenshots"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }
    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                it.maxHeapSize = "4g"
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
        optIn.addAll(
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
            "androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi",
        )
    }
}

roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

dependencies {
    testImplementation(projects.core.model)
    testImplementation(projects.core.designsystem)
    testImplementation(projects.data.settings.api)
    testImplementation(projects.feature.settings)
    testImplementation(projects.feature.account)
    testImplementation(projects.feature.link)
    testImplementation(projects.feature.feed)
    testImplementation(projects.feature.media)
    testImplementation(projects.feature.media.screen)
    testImplementation(projects.data.media.api)
    testImplementation(projects.feature.feed.screen)
    testImplementation(projects.feature.post)
    testImplementation(projects.feature.post.screen)
    testImplementation(projects.feature.inbox)
    testImplementation(projects.feature.search)
    testImplementation(projects.feature.composer)
    testImplementation(projects.feature.composer.screen)

    // Mid-transition captures of the shared element flights (SharedTransitionScreenshots).
    testImplementation(libs.circuit.foundation)
    testImplementation(libs.androidx.compose.uiTestJunit4)
    debugImplementation(libs.androidx.compose.uiTestManifest)
    testImplementation(libs.circuit.sharedelements)
    testImplementation(projects.core.navigation)
    testImplementation(libs.compose.runtime)
    testImplementation(libs.compose.ui)
    testImplementation(libs.compose.material3)
    testImplementation(libs.compose.material.icons.core)
    testImplementation(libs.androidx.activity.compose)
    testImplementation(libs.material3.adaptive)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junitRule)
}
