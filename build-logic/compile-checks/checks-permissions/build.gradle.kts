plugins {
    alias(libs.plugins.kotlinJvm)
}

// Permission rules (declared in the manifest, no platform permission APIs outside :data:permissions:impl),
// added to the compiler plugin classpath of every library module by orbit.kmp.library.
group = "com.jassycliq.orbit.buildlogic"

kotlin {
    compilerOptions {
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
    // Both are on the compiler plugin classpath already when the compiler loads this jar.
    compileOnly(project(":checks-core"))
    compileOnly(libs.kotlin.compilerEmbeddable)

    // Tests compile snippets with the real compiler, core plugin and these rules.
    testImplementation(project(":checks-core"))
    testImplementation(testFixtures(project(":checks-core")))
    testImplementation(libs.kotlin.compilerEmbeddable)
    testImplementation(libs.kotlin.test)
}

tasks.test {
    useJUnitPlatform()
}
