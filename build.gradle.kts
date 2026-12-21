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

// The compile-checks plugin's own tests run with `./gradlew jvmTest`, like every other unit test (and in CI).
tasks.register("jvmTest") {
    group = "verification"
    description = "Runs the tests of the compile-checks compiler plugin (build-logic/compile-checks)."
    dependsOn(gradle.includedBuild("compile-checks").task(":checks-compose:test"))
}
