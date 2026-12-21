plugins {
    id("orbit.feature")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":feature:media:screen"))
        implementation(project(":feature:post:screen"))
    }
}
