plugins {
    id("orbit.kmp.library")
    id("dev.zacsweers.metro")
    id("org.jetbrains.kotlin.plugin.serialization")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":data:auth:api"))
        // api: the graph must see @SourceKey on the map contributions made here.
        api(project(":data:source:api"))
        implementation(project(":data:settings:api"))
        implementation(project(":data:platform"))
        implementation(project(":core:coroutines"))
        implementation(libs.kotlinx.serializationJson)
        implementation(libs.ktor.clientCore)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlinx.coroutinesTest)
    }
}
