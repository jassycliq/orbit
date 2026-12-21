import org.gradle.api.artifacts.VersionCatalogsExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Base convention for every multiplatform module: Android (primary target) + JVM (desktop, used for
// Compose Hot Reload and fast unit tests). iOS/web can be added here later without touching modules.
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("orbit.compile-checks")
}

val libs = the<VersionCatalogsExtension>().named("libs")

kotlin {
    jvm()

    android {
        // ":feature:feed:screen" -> "com.jassycliq.orbit.feature.feed.screen"
        namespace = "com.jassycliq.orbit." + path.removePrefix(":").replace(':', '.').replace('-', '.')
        // Compose 1.13 and Coil 3.7 AARs require compileSdk 37.1+ (checked when host tests merge resources).
        compileSdk {
            version = release(libs.findVersion("android-compileSdk").get().requiredVersion.toInt()) {
                minorApiLevel = libs.findVersion("android-compileSdkMinor").get().requiredVersion.toInt()
            }
        }
        minSdk = libs.findVersion("android-minSdk").get().requiredVersion.toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        // Android resource processing (manifest merge, resource compile/link, R class) runs before every
        // compileAndroidMain, so only modules that ship resources turn it on. Compose resources are packaged
        // as Android assets and need it too. Adding a res/ or composeResources/ folder switches it on.
        androidResources {
            enable = hasAndroidResources()
        }
    }

    sourceSets.commonTest.dependencies {
        implementation(libs.findLibrary("kotlin-test").get())
    }
}

/** True when this module has Android res/ or Compose Multiplatform composeResources/ in any source set. */
fun hasAndroidResources(): Boolean {
    val sourceSets = layout.projectDirectory.dir("src").asFile.listFiles().orEmpty().filter { it.isDirectory }
    return sourceSets.any { it.resolve("composeResources").isDirectory } ||
        layout.projectDirectory.dir("src/androidMain/res").asFile.isDirectory
}

// Coroutine scopes, dispatchers and failure handling come from :core:coroutines via DI. The "coroutines" rule set
// (build-logic/compile-checks) fails the compile on self-made scopes, raw Dispatchers and hand-rolled
// CancellationException catches everywhere else; a site that really needs one takes `// coroutines-ok: <why>`.
if (path != ":core:coroutines") {
    extensions.configure<com.jassycliq.orbit.buildlogic.CompileChecksExtension> { ruleSet("coroutines") }
}

// Permissions go through :core:permissions: the "permissions" rule set fails the compile when a module passes a
// Permission its own androidMain manifest doesn't declare, or calls the platform's permission APIs itself
// (:data:permissions:impl, the framework, turns that second rule off).
extensions.configure<com.jassycliq.orbit.buildlogic.CompileChecksExtension> { ruleSet("permissions") }
