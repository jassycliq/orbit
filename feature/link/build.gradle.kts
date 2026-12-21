plugins {
    id("orbit.feature")
    id("orbit.screenshots")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":feature:link:screen"))
        // Destinations a link can open (see LinkDestinations.kt).
        implementation(project(":feature:post:screen"))
        implementation(project(":feature:feed:screen"))
        implementation(project(":feature:profile:screen"))
        implementation(project(":feature:media:screen"))
        implementation(project(":data:source:api"))
    }
}
