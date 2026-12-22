// Hands features the repositories of the active source session. Each session is a Metro graph extension
// (SourceSessionScope); source modules contribute their implementations into `Map<SourceKind, …>` in that
// scope with `@SourceKey`, and the session takes its kind's. Nothing here knows any source's API.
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
        // The cache folder, and the stores Settings measures and clears.
        implementation(project(":core:mediacache"))
        implementation(project(":data:platform"))
        implementation(libs.kotlinx.serializationJson)
    }
    sourceSets.commonTest.dependencies {
        implementation(project(":data:settings:testing"))
        implementation(project(":data:source:testing"))
        implementation(libs.kotlinx.coroutinesTest)
    }
}
