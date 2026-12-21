plugins {
    id("orbit.feature")
    id("orbit.screenshots")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":feature:communities:screen"))
        implementation(project(":feature:feed:screen"))
        implementation(project(":feature:account:screen"))
        implementation(project(":feature:profile:screen"))
        implementation(project(":feature:post:screen"))
        implementation(project(":data:source:api"))
        implementation(project(":data:auth:api"))
        implementation(project(":data:settings:api"))
    }
}
