// Hardware-keyboard shortcuts shared by every screen (Android tablets/foldables/Chromebooks and desktop): the
// command set and its key bindings, the per-window dispatcher that hands a command to the screen on show (deepest
// first), and the root focus host that turns key presses into commands. No UI of its own and no resources, so it
// stays cheap to compile; list cursors live in :core:designsystem and the shortcuts sheet in :feature:app.
plugins {
    id("orbit.kmp.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(libs.compose.runtime)
        implementation(libs.compose.ui)
        implementation(libs.compose.foundation)
        // RecordLifecycle: a screen's shortcuts work only while it's the one on show.
        implementation(libs.circuit.foundation)
        // Keyboard back goes through the same back dispatcher as the system back gesture.
        implementation(libs.androidx.navigationevent)
        implementation(libs.androidx.navigationevent.compose)
    }
}
