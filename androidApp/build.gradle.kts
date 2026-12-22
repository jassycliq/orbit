import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.androidxBaselineprofile)
    id("orbit.compile-checks")
}

orbitChecks { ruleSet("compose", "permissions") }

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
        // The release workflow passes a rising build number; the in-app updater compares it with latest.json.
        versionCode = providers.gradleProperty("orbit.versionCode").orNull?.toInt() ?: 1
        versionName = providers.gradleProperty("orbit.versionName").orNull ?: "0.1.0-dev"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    // CI signs releases with the key in the ORBIT_KEYSTORE_* secrets (decoded to a file by ci.yml), so every
    // published APK installs over the last one. Without it (local builds) release falls back to the debug key.
    val releaseKeystore = providers.environmentVariable("ORBIT_KEYSTORE_FILE").orNull
    val releaseKeyPassword = providers.environmentVariable("ORBIT_KEYSTORE_PASSWORD").orNull
    signingConfigs {
        if (releaseKeystore != null && releaseKeyPassword != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = releaseKeyPassword
                keyAlias = "orbit"
                keyPassword = releaseKeyPassword
            }
        }
    }
    buildTypes {
        getByName("release") {
            // R8 in full mode (AGP 9's default), plus resource shrinking. Keep rules: proguard-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// HTTP stays off, except in the two builds :baselineprofile drives, whose feed comes from a server on the device
// (LocalLemmy). Set per variant: the profile plugin creates their build types as copies of release.
androidComponents.onVariants { variant ->
    val driven = variant.buildType == "benchmarkRelease" || variant.buildType == "nonMinifiedRelease"
    variant.manifestPlaceholders.put("cleartextTraffic", driven.toString())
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
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.circuit.runtime)
    implementation(libs.kotlinx.coroutinesCore)
    debugImplementation(libs.compose.uiTooling)
    // Profiling builds (-Porbit.metroTracing=true; see orbit.app-root): this registers the global AndroidX Tracer
    // at startup, which records once Android Studio's profiler asks for it, and the AppGraph traces with it.
    if (providers.gradleProperty("orbit.metroTracing").orNull.toBoolean()) {
        runtimeOnly(libs.androidx.tracing.wire)
    }
}
