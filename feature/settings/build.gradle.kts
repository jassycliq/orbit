plugins {
    id("orbit.feature")
    id("orbit.screenshots")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":feature:settings:screen"))
        implementation(project(":data:settings:api"))
        implementation(project(":data:update:api"))
    }
}
