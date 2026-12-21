plugins {
    id("orbit.kmp.library")
    // Only for the runtime annotations ([SourceKey], [SessionScoped]); this module declares no bindings.
    id("dev.zacsweers.metro")
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(project(":core:model"))
        api(libs.kotlinx.coroutinesCore)
    }
}
