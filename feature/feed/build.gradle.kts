plugins {
    id("orbit.feature")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":core:media"))
        implementation(project(":feature:feed:screen"))
        implementation(project(":feature:post:screen"))
        implementation(project(":feature:media:screen"))
        implementation(project(":feature:composer:screen"))
        implementation(project(":feature:settings:screen"))
        implementation(project(":data:source:api"))
        implementation(project(":data:auth:api"))
        implementation(project(":data:settings:api"))
    }
}
