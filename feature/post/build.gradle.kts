plugins {
    id("orbit.feature")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":feature:post:screen"))
        implementation(project(":feature:feed:screen"))
        implementation(project(":feature:media:screen"))
        implementation(project(":feature:profile:screen"))
        implementation(project(":data:reddit:api"))
    }
}
