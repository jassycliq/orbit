plugins {
    id("orbit.kmp.library")
    id("dev.zacsweers.metro")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":data:settings:api"))
        implementation(project(":data:platform"))
        implementation(project(":core:coroutines"))
    }
}
