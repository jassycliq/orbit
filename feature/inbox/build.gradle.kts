plugins {
    id("orbit.feature")
    id("orbit.screenshots")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":feature:inbox:screen"))
        implementation(project(":feature:post:screen"))
        implementation(project(":feature:account:screen"))
        implementation(project(":data:source:api"))
        implementation(project(":data:auth:api"))
    }
}
