plugins {
    id("orbit.feature")
    id("orbit.screenshots")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":feature:account:screen"))
        implementation(project(":feature:settings:screen"))
        implementation(project(":feature:profile:screen"))
        implementation(project(":data:auth:api"))
        implementation(project(":data:source:api"))
        implementation(project(":data:settings:api"))
    }
}
