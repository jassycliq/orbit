plugins {
    id("orbit.feature")
    id("orbit.screenshots")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":core:media"))
        implementation(project(":feature:feed:screen"))
        implementation(project(":feature:communities:screen"))
        implementation(project(":feature:post:screen"))
        implementation(project(":feature:profile:screen"))
        implementation(project(":feature:media:screen"))
        implementation(project(":feature:composer:screen"))
        implementation(project(":feature:settings:screen"))
        implementation(project(":data:source:api"))
        implementation(project(":data:auth:api"))
        implementation(project(":data:settings:api"))
        implementation(project(":data:media:api"))
    }
    sourceSets.commonTest.dependencies {
        implementation(project(":data:settings:testing"))
        implementation(project(":data:source:testing"))
    }
}
