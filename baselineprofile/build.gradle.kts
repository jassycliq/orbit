// Records :androidApp's baseline profile (AOT-compiled at install) and startup profile (R8 puts those classes
// first in classes.dex). Runs only when asked (`generateBaselineProfile`), on the managed device below or a
// connected phone, so it costs nothing in a normal build. Also holds the scroll benchmark. The output is committed under
// androidApp/src/release/generated/baselineProfiles. See README, "Release build".
plugins {
    alias(libs.plugins.androidTest)
    alias(libs.plugins.androidxBaselineprofile)
}

android {
    namespace = "com.jassycliq.orbit.baselineprofile"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // The scroll benchmark compares builds on one emulator; Macrobenchmark refuses to run there unless told so.
        testInstrumentationRunnerArguments["androidx.benchmark.suppressErrors"] = "EMULATOR"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    targetProjectPath = ":androidApp"

    // An emulator Gradle downloads and boots itself (needs KVM: GitHub's Linux runners have it, this
    // container and apksim don't). AOSP image without Play services, so profile collection needs no root.
    testOptions.managedDevices.localDevices.create("pixel6Api35") {
        device = "Pixel 6"
        apiLevel = 35
        systemImageSource = "aosp"
    }
}

baselineProfile {
    managedDevices += "pixel6Api35"
    // `-Porbit.profiles.connected` records on a phone plugged into adb instead of the managed emulator.
    useConnectedDevices = providers.gradleProperty("orbit.profiles.connected").isPresent
}

dependencies {
    implementation(libs.androidx.test.junit)
    implementation(libs.androidx.uiautomator)
    implementation(libs.androidx.benchmark.macroJunit4)
}
