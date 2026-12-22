plugins {
    id("orbit.kmp.library")
    id("dev.zacsweers.metro")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":data:settings:api"))
        // The source-session scope and qualifier its per-source stores bind into.
        implementation(project(":data:source:api"))
        implementation(project(":data:platform"))
        implementation(project(":core:coroutines"))
        // Binds the media cache size setting for the cache budget.
        implementation(project(":core:mediacache"))
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlinx.coroutinesTest)
    }
}
