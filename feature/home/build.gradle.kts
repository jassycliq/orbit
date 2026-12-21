plugins {
    id("orbit.feature")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":feature:home:screen"))
        implementation(project(":feature:feed:screen"))
        implementation(project(":feature:communities:screen"))
        implementation(project(":feature:inbox:screen"))
        implementation(project(":feature:search:screen"))
        implementation(project(":data:source:api"))
        implementation(project(":data:auth:api"))
        implementation(project(":feature:account:screen"))
        implementation(project(":feature:settings:screen"))
        implementation(libs.compose.material3.navigationSuite)
        // SlideOverNavDecoration: full-width back/forward swipes on each tab's stack.
        implementation(libs.circuitx.gestureNavigation)
    }
}
