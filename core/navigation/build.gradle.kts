// Navigation infrastructure: the @CommonParcelize annotation the :screen modules register with the
// parcelize plugin, and the Android predictive-back bridge into Circuit. Owns no Screens itself.
plugins {
    id("orbit.kmp.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(libs.compose.runtime)
        implementation(libs.circuit.foundation)
    }
    sourceSets.androidMain.dependencies {
        implementation(libs.androidx.activity.compose)
        implementation(libs.androidx.navigationevent)
        implementation(libs.androidx.navigationevent.compose)
    }
}
