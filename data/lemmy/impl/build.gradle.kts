// Lemmy behind the source-neutral API: content, inbox, composer lookups and password sign-in, contributed
// into the graph's source maps with @SourceKey(SourceKind.Lemmy). Talks to the instance's /api/v3, which
// Lemmy 0.19 serves and Lemmy 1.0 keeps.
plugins {
    id("orbit.kmp.library")
    id("dev.zacsweers.metro")
    id("org.jetbrains.kotlin.plugin.serialization")
}

kotlin {
    sourceSets.commonMain.dependencies {
        // api: the graph must see @SourceKey on the map contributions made here.
        api(project(":data:source:api"))
        implementation(project(":data:auth:api"))
        implementation(project(":data:settings:api"))
        implementation(project(":core:coroutines"))
        implementation(project(":data:platform"))
        implementation(libs.kotlinx.serializationJson)
        implementation(libs.ktor.clientCore)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlinx.coroutinesTest)
        implementation(libs.ktor.clientMock)
    }
}
