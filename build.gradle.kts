plugins {
    // Load each plugin once at the root so subprojects share one classloader.
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.metro) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.roborazzi) apply false
    id("orbit.module-graph") apply false
}

// One dependency rule set for every module, including ones that skip the convention plugins (ModuleGraph in
// build-logic): only :shared may collect feature and data implementations.
subprojects {
    apply(plugin = "orbit.module-graph")
}
