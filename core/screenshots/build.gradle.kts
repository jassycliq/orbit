// Shared helpers for the Roborazzi screenshot tests that live in each feature module (see orbit.screenshots):
// the Robolectric runner setup, snapshot()/screenSnapshot() rendered in OrbitTheme, device qualifiers and
// sample posts/comments/inbox items. Test support only: modules use it from androidHostTest, never main.
//
// Android-only (no jvm target) because Robolectric and Roborazzi are Android host-test tools.
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    android {
        namespace = "com.jassycliq.orbit.core.screenshots"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
        }
    }
    sourceSets.all {
        languageSettings.optIn("androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi")
    }
    sourceSets.androidMain.dependencies {
        api(project(":core:model"))
        api(project(":core:designsystem"))
        api(libs.compose.runtime)
        api(libs.compose.ui)
        api(libs.compose.material3)
        api(libs.material3.adaptive)
        api(libs.junit)
        api(libs.robolectric)
        api(libs.roborazzi)
        api(libs.roborazzi.compose)
        api(libs.roborazzi.junitRule)
        // Frame-by-frame tests (ReducedMotion.kt) drive the clock through the Compose test rule.
        api(libs.androidx.compose.uiTestJunit4)
        implementation(libs.androidx.compose.uiTestManifest)
        implementation(libs.androidx.activity.compose)
        // Stand-in pictures (PlainPictures.kt).
        implementation(libs.coil.compose)
    }
}
