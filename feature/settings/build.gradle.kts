plugins {
    id("orbit.feature")
    id("orbit.screenshots")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":feature:settings:screen"))
        implementation(project(":data:settings:api"))
        implementation(project(":data:update:api"))
        // Filters & Blocks' blocked users list and the App lock page.
        implementation(project(":data:source:api"))
        implementation(project(":data:applock:api"))
        implementation(project(":feature:profile:screen"))
        // Settings › Media: the media cache's size and Clear media cache.
        implementation(project(":core:mediacache"))
    }
    sourceSets.commonTest.dependencies {
        implementation(project(":data:settings:testing"))
        implementation(project(":data:source:testing"))
    }
}
