// Lemmy and PieFed behind the source-neutral API: content, inbox, composer lookups and password sign-in,
// contributed into the session's source maps under @SourceKey(SourceKind.Lemmy) and (PieFed). Lemmy's /api/v3
// (Lemmy 0.19 and 1.0) and PieFed's Lemmy-style /api/alpha share one client; LemmyDialect holds the differences.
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
