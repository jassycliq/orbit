plugins {
    id("orbit.kmp.library")
    id("dev.zacsweers.metro")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":data:imgur:api"))
        implementation(project(":data:settings:api"))
        implementation(libs.kotlinx.serializationJson)
        implementation(libs.ktor.clientCore)
    }
    sourceSets.commonTest.dependencies {
        implementation(project(":data:settings:testing"))
        implementation(libs.kotlinx.coroutinesTest)
        implementation(libs.ktor.clientMock)
    }
}
