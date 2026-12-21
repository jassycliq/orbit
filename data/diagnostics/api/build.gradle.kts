// What the app sees of crash reports: the last crash's report, kept until it's shared or dismissed. Recording
// them (an uncaught-exception handler writing to a file) lives in :data:diagnostics:impl.
plugins {
    id("orbit.kmp.library")
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(libs.kotlinx.coroutinesCore)
    }
}
