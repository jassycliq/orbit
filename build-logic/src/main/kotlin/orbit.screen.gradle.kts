import org.gradle.api.artifacts.VersionCatalogsExtension

// A :feature:<name>:screen leaf: just the feature's Circuit Screen(s), @CommonParcelize so the saveable
// back stack survives process death on Android. Other features depend on this (never on the feature
// impl) to navigate to it.
plugins {
    id("orbit.kmp.library")
    id("org.jetbrains.kotlin.plugin.parcelize")
}

val libs = the<VersionCatalogsExtension>().named("libs")

kotlin {
    android {
        compilerOptions {
            freeCompilerArgs.addAll(
                "-P",
                "plugin:org.jetbrains.kotlin.parcelize:additionalAnnotation=com.jassycliq.orbit.core.navigation.CommonParcelize",
            )
        }
    }
    sourceSets.commonMain.dependencies {
        api(project(":core:navigation"))
        api(libs.findLibrary("circuit-runtime").get())
    }
}

// A :screen module is a leaf that every navigating feature compiles against, so it carries only Screen
// arguments: it may depend on :core:* modules and nothing else.
val owner = path
configurations.configureEach {
    dependencies.withType<ProjectDependency>().configureEach {
        val target = this.path
        check(target == owner || target.startsWith(":core:")) {
            "$owner must not depend on $target. :screen modules may depend on :core:* modules only."
        }
    }
}
