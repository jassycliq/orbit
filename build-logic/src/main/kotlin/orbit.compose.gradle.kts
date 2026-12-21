import org.gradle.api.artifacts.VersionCatalogsExtension

// Compose Multiplatform on top of orbit.kmp.library (re-applied so the kotlin {} extension exists when
// Gradle's accessor probe applies this plugin in isolation).
plugins {
    id("orbit.kmp.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

val libs = the<VersionCatalogsExtension>().named("libs")

kotlin {
    // Material 3 Expressive is the design language; most of it is stable in material3 1.13, the rest
    // (LoadingIndicator, some motion APIs) is opted into project-wide rather than per call site.
    sourceSets.all {
        languageSettings.optIn("androidx.compose.material3.ExperimentalMaterial3Api")
        languageSettings.optIn("androidx.compose.material3.ExperimentalMaterial3ExpressiveApi")
        languageSettings.optIn("androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi")
    }
    sourceSets.commonMain.dependencies {
        implementation(libs.findLibrary("compose-runtime").get())
        implementation(libs.findLibrary("compose-foundation").get())
        implementation(libs.findLibrary("compose-material3").get())
        implementation(libs.findLibrary("compose-material-icons-core").get())
        implementation(libs.findLibrary("compose-ui").get())
        implementation(libs.findLibrary("compose-ui-backhandler").get())
        implementation(libs.findLibrary("compose-components-resources").get())
        implementation(libs.findLibrary("compose-uiToolingPreview").get())
        implementation(libs.findLibrary("androidx-lifecycle-runtimeCompose").get())
    }
}

// User-facing text lives in src/commonMain/composeResources/values/strings.xml. Each module gets its own
// generated `Res` under "<module package>.resources" (":feature:feed" -> com.jassycliq.orbit.feature.feed.resources).
compose.resources {
    packageOfResClass = "com.jassycliq.orbit." + path.removePrefix(":").replace(':', '.').replace('-', '.') + ".resources"
}
