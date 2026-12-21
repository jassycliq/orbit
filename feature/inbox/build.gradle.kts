plugins {
    id("orbit.feature")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":feature:inbox:screen"))
        implementation(project(":feature:post:screen"))
        implementation(project(":feature:account:screen"))
        implementation(project(":data:reddit:api"))
        implementation(project(":data:auth:api"))
    }
}
