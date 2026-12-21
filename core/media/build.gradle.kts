// Inline video/GIF playback. Common code owns the player state, controls and Apollo's feed behaviors;
// Also saves media to the gallery and reports whether the network is unmetered (Wi-Fi-only autoplay),
// hands YouTube links to the YouTube app, and applies Apollo's Smart Rotation Lock.
// Android plays through Media3 ExoPlayer (progressive mp4 + v.redd.it HLS with audio). Desktop has no
// player yet and falls back to the poster + "open in browser".
plugins {
    id("orbit.compose")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":core:model"))
        implementation(project(":core:coroutines"))
        implementation(project(":core:designsystem"))
        implementation(libs.kotlinx.coroutinesCore)
    }
    sourceSets.androidMain.dependencies {
        implementation(libs.media3.exoplayer)
        implementation(libs.media3.exoplayerHls)
        implementation(libs.media3.uiCompose)
    }
}
