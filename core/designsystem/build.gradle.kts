// Material 3 Expressive theme built from design/orbit.tokens.json (see design/DESIGN.md), adaptive window
// info, and the shared Orbit components (swipe actions, vote controls, comment thread rails, remote images).
plugins {
    id("orbit.compose")
    id("orbit.design-tokens")
    id("orbit.screenshots")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":core:model"))
        api(libs.material3.adaptive)
        api(libs.coil.compose)
        // Shared element transitions: the root layout and the Navigation scope come from Circuit.
        implementation(libs.circuit.sharedelements)
    }
}

// Shared action labels (Upvote, Save, Open in browser…) are used by every feature's sheets.
compose.resources {
    publicResClass = true
}
