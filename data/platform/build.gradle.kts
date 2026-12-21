// Platform infrastructure the composition root uses to build app-wide singletons: the DataStore file
// location, the Ktor engine, and the PlatformContext handle. No DI here.
plugins {
    id("orbit.kmp.library")
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(libs.datastore.preferencesCore)
        api(libs.ktor.clientCore)
    }
    sourceSets.androidMain.dependencies {
        implementation(libs.ktor.clientOkhttp)
    }
    sourceSets.jvmMain.dependencies {
        implementation(libs.ktor.clientCio)
    }
    sourceSets.jvmTest.dependencies {
        implementation(libs.kotlinx.coroutinesTest)
    }
}
