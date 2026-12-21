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

// "Don't use hard-coded strings": user-facing text in main sources must come from those resources. The check
// runs with the module's unit tests, so `./gradlew jvmTest` (and CI) catches new literals.
val checkUiStrings = tasks.register<com.jassycliq.orbit.buildlogic.CheckUserFacingStringsTask>("checkUiStrings") {
    group = "verification"
    description = "Fails on hard-coded user-facing text in main Kotlin sources."
    sources.from(fileTree("src") { include("*Main/kotlin/**/*.kt") })
    projectDir.set(layout.projectDirectory)
    report.set(layout.buildDirectory.file("reports/checkUiStrings.txt"))
}
tasks.matching { it.name == "jvmTest" || it.name == "check" }.configureEach { dependsOn(checkUiStrings) }

// Components with a :core:designsystem wrapper (buttons and clickables today: throttleFirst + loading) must be
// used through it; the banned list is DesignSystemImports.BANNED. Runs with jvmTest like checkUiStrings.
val checkDesignSystemImports = tasks.register<com.jassycliq.orbit.buildlogic.CheckDesignSystemImportsTask>("checkDesignSystemImports") {
    group = "verification"
    description = "Fails on raw Material/foundation components that have a design-system wrapper."
    sources.from(fileTree("src") { include("*Main/kotlin/**/*.kt") })
    projectDir.set(layout.projectDirectory)
    report.set(layout.buildDirectory.file("reports/checkDesignSystemImports.txt"))
}
tasks.matching { it.name == "jvmTest" || it.name == "check" }.configureEach { dependsOn(checkDesignSystemImports) }

// Compose rules from build-logic/compile-checks (e.g. one-line slot lambdas go in as named arguments).
apply(plugin = "orbit.compile-checks")
extensions.configure<com.jassycliq.orbit.buildlogic.CompileChecksExtension> { ruleSet("compose") }
