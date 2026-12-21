import org.gradle.api.artifacts.VersionCatalogsExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Base convention for every multiplatform module: Android (primary target) + JVM (desktop, used for
// Compose Hot Reload and fast unit tests). iOS/web can be added here later without touching modules.
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

val libs = the<VersionCatalogsExtension>().named("libs")

kotlin {
    jvm()

    android {
        // ":feature:feed:screen" -> "com.jassycliq.orbit.feature.feed.screen"
        namespace = "com.jassycliq.orbit." + path.removePrefix(":").replace(':', '.').replace('-', '.')
        compileSdk = libs.findVersion("android-compileSdk").get().requiredVersion.toInt()
        minSdk = libs.findVersion("android-minSdk").get().requiredVersion.toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
    }

    sourceSets.commonTest.dependencies {
        implementation(libs.findLibrary("kotlin-test").get())
    }
}
