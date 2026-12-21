// Crash reports: an uncaught-exception handler writes the stack trace to a file before the process dies, and
// the next launch offers it for sharing. Joins the app graph through orbit.app-root like any data impl.
plugins {
    id("orbit.kmp.library")
    id("dev.zacsweers.metro")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":data:diagnostics:api"))
        implementation(project(":data:platform"))
        implementation(project(":core:coroutines"))
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlinx.coroutinesTest)
    }
}
