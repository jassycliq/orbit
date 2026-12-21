// What the app sees of the app lock (Apollo's Passcode): its settings, whether Orbit is locked right now, and
// unlocking through the platform's own prompt. The Android biometric/screen-lock implementation lives in
// :data:applock:impl.
plugins {
    id("orbit.kmp.library")
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(libs.kotlinx.coroutinesCore)
    }
}
