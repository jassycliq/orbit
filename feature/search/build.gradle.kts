plugins {
    id("orbit.feature")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":feature:search:screen"))
        implementation(project(":feature:feed:screen"))
        implementation(project(":data:source:api"))
    }
}
