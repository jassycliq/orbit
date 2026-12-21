// What the app sees of self-updates: the update state and the actions on it. The GitHub Releases
// implementation (manifest check, download, install) lives in :data:update:impl.
plugins {
    id("orbit.kmp.library")
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(libs.kotlinx.coroutinesCore)
    }
}
