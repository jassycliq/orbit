plugins {
    alias(libs.plugins.kotlinJvm)
}

// Resolved by the orbit.compile-checks convention plugin as group:name; the root build substitutes this project.
group = "com.jassycliq.orbit.buildlogic"

kotlin {
    compilerOptions {
        // Loaded by the Kotlin compiler on the build's JDK (21 locally and in CI).
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
        freeCompilerArgs.addAll("-Xcontext-parameters")
        optIn.add("org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi")
    }
}

dependencies {
    // Provided by the Kotlin compiler that loads the plugin; same version as the app's Kotlin.
    compileOnly(libs.kotlin.compilerEmbeddable)

    testImplementation(libs.kotlin.compilerEmbeddable)
    testImplementation(libs.kotlin.test)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.test {
    useJUnitPlatform()
}
