plugins { `kotlin-dsl` }

dependencies {
    implementation(libs.plugin.kotlinMultiplatform)
    implementation(libs.plugin.androidKmpLibrary)
    implementation(libs.plugin.compose)
    implementation(libs.plugin.composeCompiler)
    implementation(libs.plugin.metro)
    implementation(libs.plugin.kotlinSerialization)
}
