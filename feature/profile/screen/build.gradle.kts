plugins {
    id("orbit.screen")
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(project(":core:model"))
    }
}
