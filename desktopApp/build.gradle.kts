import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    id("orbit.compile-checks")
}

orbitChecks { ruleSet("compose", "permissions") }

dependencies {
    implementation(projects.shared)
    // Window icon (Orbit's vector app icon lives with the design system's resources).
    implementation(projects.core.designsystem)
    implementation(libs.compose.components.resources)
    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)
}

compose.desktop {
    application {
        mainClass = "com.jassycliq.orbit.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "Orbit"
            packageVersion = "1.0.0"
        }
    }
}
