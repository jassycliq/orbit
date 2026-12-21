import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.androidxBaselineprofile)
    id("orbit.compile-checks")
}

orbitChecks { ruleSet("compose") }

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

android {
    namespace = "com.jassycliq.orbit"
    // Compose 1.13 and Coil 3.7 AARs require compileSdk 37.1+.
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.jassycliq.orbit"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1.0"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            // R8 in full mode (AGP 9's default), plus resource shrinking. Keep rules: proguard-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Personal build: sign release with the debug key so it installs without a keystore.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// Ships the profiles :baselineprofile records (committed in src/main/generated/baselineProfiles): the baseline
// profile is compiled ahead of time at install (profileinstaller does it for APKs installed outside Play), and
// the startup profile makes R8 lay out startup code first in classes.dex. Recording is a manual step that needs a
// device; normal builds only read the committed files. See README, "Release build".
baselineProfile {
    mergeIntoMain = true
    saveInSrc = true
    automaticGenerationDuringBuild = false
    dexLayoutOptimization = true
}

dependencies {
    baselineProfile(projects.baselineprofile)
    implementation(projects.shared)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.activity.compose)
    implementation(libs.circuit.runtime)
    implementation(libs.kotlinx.coroutinesCore)
    debugImplementation(libs.compose.uiTooling)
}
