plugins { `kotlin-dsl` }

dependencies {
    implementation(libs.plugin.kotlinMultiplatform)
    implementation(libs.plugin.androidKmpLibrary)
    implementation(libs.plugin.compose)
    implementation(libs.plugin.composeCompiler)
    implementation(libs.plugin.metro)
    implementation(libs.plugin.kotlinSerialization)

    // Tests for the design-token linter; :core:designsystem:jvmTest runs them (see orbit.design-tokens).
    testImplementation(kotlin("test"))
}
