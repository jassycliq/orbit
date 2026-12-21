plugins {
    id("orbit.feature")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":feature:home:screen"))
        implementation(project(":feature:feed:screen"))
        implementation(project(":feature:search:screen"))
        implementation(project(":feature:account:screen"))
        implementation(project(":feature:settings:screen"))
        implementation(project(":data:auth:api"))
        implementation(libs.compose.material3.navigationSuite)
    }
}
