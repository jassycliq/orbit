plugins {
    id("orbit.feature")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":core:media"))
        implementation(project(":data:media:api"))
        implementation(project(":feature:media:screen"))
        implementation(project(":feature:post:screen"))
    }
}
