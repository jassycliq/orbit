// Pure domain types + logic (no Compose, no DI). Everything else depends inward on this.
plugins {
    id("orbit.kmp.library")
    // What the content cache keeps on disk is serialized as these types.
    id("org.jetbrains.kotlin.plugin.serialization")
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(libs.kotlinx.serializationCore)
    }
}
