// Inline video/GIF playback. Common code owns the player state, controls and Apollo's feed behaviors;
// Also saves media to the gallery and reports whether the network is unmetered (Wi-Fi-only autoplay),
// hands YouTube links to the YouTube app and other web links to an in-app Custom Tab, and applies
// Apollo's Smart Rotation Lock. SharedVideoPlayers (one live player per stream, shared by every view) and
// RotationRequests are app-scoped singletons from the graph, provided to composables by OrbitApp.
// Android plays through Media3 ExoPlayer (progressive mp4 + v.redd.it HLS with audio), reading through one disk
// cache that AndroidVideoEngine also fills ahead of playback (PreloadVideo). Desktop has no
// player yet and falls back to the poster + "open in browser".
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget

plugins {
    id("orbit.compose")
    id("dev.zacsweers.metro")
}

kotlin {
    // Robolectric tests for the Media3 player wrapper (ExoPlayer needs an Android Looper): testAndroidHostTest.
    extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
        withHostTest {}
    }
    sourceSets.commonMain.dependencies {
        implementation(project(":core:model"))
        implementation(project(":core:coroutines"))
        // The media cache budget the video cache sizes itself from, and the MediaStore it registers as.
        implementation(project(":core:mediacache"))
        implementation(project(":core:designsystem"))
        implementation(project(":core:permissions"))
        implementation(libs.kotlinx.coroutinesCore)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlinx.coroutinesTest)
    }
    sourceSets.androidMain.dependencies {
        // One surface per player and Media3 video stills, behind the shared video surface setting.
        implementation(project(":core:coil-media3"))
        implementation(libs.media3.exoplayer)
        implementation(libs.media3.exoplayerHls)
        implementation(libs.media3.uiCompose)
        // "Open Links in": web links in a Custom Tab over Orbit.
        implementation(libs.androidx.browser)
    }
    sourceSets.getByName("androidHostTest").dependencies {
        implementation(libs.junit)
        implementation(libs.robolectric)
    }
}
