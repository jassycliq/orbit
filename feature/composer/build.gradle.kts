plugins {
    id("orbit.feature")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":feature:composer:screen"))
        implementation(project(":data:reddit:api"))
    }
}
