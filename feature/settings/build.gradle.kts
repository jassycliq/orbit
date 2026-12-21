plugins {
    id("orbit.feature")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":feature:settings:screen"))
        implementation(project(":data:settings:api"))
    }
}
