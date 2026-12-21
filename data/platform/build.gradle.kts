// Platform infrastructure: the DataStore file location, the Ktor engine, the PlatformContext handle and
// the secret cipher, plus InfraBindings, which contributes the app-wide singletons built from them to
// AppScope (plain Metro, no Circuit).
plugins {
    id("orbit.kmp.library")
    id("dev.zacsweers.metro")
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(libs.datastore.preferencesCore)
        api(libs.ktor.clientCore)
        implementation(libs.kotlinx.coroutinesCore)
        implementation(libs.kotlinx.serializationJson)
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
