// The one on-disk media cache budget, from DI: the size the user picked (default 1 GB), split between the image
// loader's disk cache (owned here) and the video cache (:core:media registers it as a MediaStore), plus clearing
// and measuring every store at once for Settings. No Compose, so data impls and features compile against it cheaply.
plugins {
    id("orbit.kmp.library")
    id("dev.zacsweers.metro")
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(project(":core:model"))
        implementation(project(":core:coroutines"))
        // The image loader's DiskCache interface (and okio, which it exposes).
        api(libs.coil.core)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlinx.coroutinesTest)
    }
}
