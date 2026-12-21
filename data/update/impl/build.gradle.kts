// Self-updates from GitHub Releases: reads the latest.json manifest CI publishes with each release, and on
// Android streams the newer APK into a PackageInstaller session (checksum-verified before commit). Desktop and
// debug builds never offer updates. Joins the app graph through orbit.app-root like any data impl.
plugins {
    id("orbit.kmp.library")
    id("dev.zacsweers.metro")
    id("org.jetbrains.kotlin.plugin.serialization")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":data:update:api"))
        implementation(project(":data:platform"))
        implementation(project(":core:coroutines"))
        implementation(project(":core:permissions"))
        implementation(libs.kotlinx.serializationJson)
        implementation(libs.ktor.clientCore)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlinx.coroutinesTest)
        implementation(libs.ktor.clientMock)
    }
}
