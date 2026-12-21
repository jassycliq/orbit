// The app lock: settings in the app DataStore, the lock/unlock timing, and on Android the system
// BiometricPrompt (fingerprint, face or the screen lock PIN/pattern, so Orbit stores no passcode) plus a hidden
// Recents preview while the lock is on. Desktop has no prompt, so the lock reports itself unsupported there.
// Joins the app graph through orbit.app-root like any data impl.
plugins {
    id("orbit.kmp.library")
    id("dev.zacsweers.metro")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":data:applock:api"))
        implementation(project(":data:platform"))
        implementation(project(":core:coroutines"))
        implementation(project(":core:permissions"))
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlinx.coroutinesTest)
    }
}
