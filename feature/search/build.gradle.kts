plugins {
    id("orbit.feature")
    id("orbit.screenshots")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":feature:search:screen"))
        implementation(project(":feature:feed:screen"))
        implementation(project(":data:source:api"))
    }
}
