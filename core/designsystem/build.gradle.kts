// Material 3 Expressive theme built from design/orbit.tokens.json (see design/DESIGN.md), adaptive window
// info, and the shared Orbit components (swipe actions, vote controls, comment thread rails, remote images).
plugins {
    id("orbit.compose")
    id("orbit.design-tokens")
    id("orbit.screenshots")
}

// MediaFlight and isScreenSettled are made of Compose's own state here, so nobody else has to read it.
orbitChecks { disable("raw-flight-state") }

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":core:model"))
        // Share as Image encodes off the main thread with the app's IO dispatcher.
        implementation(project(":core:coroutines"))
        api(libs.material3.adaptive)
        // The two-pane layout (OrbitListDetail.kt), its directive (WindowAdaptive.kt) and its back handling.
        implementation(libs.material3.adaptive.layout)
        implementation(project(":core:navigation"))
        api(libs.coil.compose)
        // Shared element transitions: the root layout and the Navigation scope come from Circuit.
        implementation(libs.circuit.sharedelements)
        // RecordLifecycle: scroll-to-top follows the screen on show.
        implementation(libs.circuit.foundation)
        // Keyboard list cursors (KeyboardList.kt) take commands from the shared shortcut plumbing.
        api(project(":core:keyboard"))
    }
    // Animated GIF/WebP decoding (AnimatedImages.kt); Android-only artifact.
    // SystemBarIcons re-runs the activity's enableEdgeToEdge with Orbit's theme instead of the system's.
    sourceSets.androidMain.dependencies {
        implementation(libs.coil.gif)
        implementation(libs.androidx.activity)
    }
}

// Shared action labels (Upvote, Save, Open in browser…) are used by every feature's sheets.
compose.resources {
    publicResClass = true
}
