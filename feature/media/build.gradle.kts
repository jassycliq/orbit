plugins {
    id("orbit.feature")
    id("orbit.screenshots")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":core:media"))
        implementation(project(":data:media:api"))
        implementation(project(":data:settings:api"))
        implementation(project(":data:source:api"))
        implementation(project(":feature:media:screen"))
        implementation(project(":feature:post:screen"))
    }
    sourceSets.commonTest.dependencies {
        implementation(project(":data:settings:testing"))
        implementation(project(":data:source:testing"))
    }
}
