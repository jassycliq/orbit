plugins {
    alias(libs.plugins.kotlinJvm)
    `java-test-fixtures`
}

// The compiler plugin: rule plumbing only. Rule sets (checks-compose, ...) register theirs through
// META-INF/services. orbit.compile-checks resolves this as group:name; the root build substitutes the project.
group = "com.jassycliq.orbit.buildlogic"

kotlin {
    compilerOptions {
        // Loaded by the Kotlin compiler on the build's JDK (21 locally and in CI).
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
        freeCompilerArgs.addAll("-Xcontext-parameters")
        optIn.add("org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi")
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    // Provided by the Kotlin compiler that loads the plugin; same version as the app's Kotlin.
    compileOnly(libs.kotlin.compilerEmbeddable)

    // CheckHarness: rule-set tests compile snippets with the real compiler and this plugin.
    testFixturesImplementation(libs.kotlin.compilerEmbeddable)
    testFixturesImplementation(libs.kotlin.test)
}
