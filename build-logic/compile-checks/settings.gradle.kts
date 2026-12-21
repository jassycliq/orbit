// Compile-time checks for Orbit: a Kotlin compiler plugin whose FIR checkers fail the compile on code that
// breaks the repo's rules. Included from the root build so modules resolve it by project substitution.
dependencyResolutionManagement {
    repositories { mavenCentral() }
    versionCatalogs { create("libs") { from(files("../../gradle/libs.versions.toml")) } }
}
pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "compile-checks"
