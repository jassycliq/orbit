// Implements :core:permissions' `Permissions`: on Android the only code that calls the platform's permission
// APIs (checkSelfPermission, the request contract, BiometricManager, canRequestPackageInstalls, ...), so the
// `permissions` compile check is off here and on everywhere else. Desktop grants what it can do and reports the
// rest unsupported. Joins the app graph through orbit.app-root like any data impl. Declares no manifest
// permissions itself: each module that uses one declares it.
plugins {
    id("orbit.kmp.library")
    id("dev.zacsweers.metro")
}

orbitChecks { disable("permission-apis") }

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(project(":core:permissions"))
        implementation(project(":core:coroutines"))
        implementation(project(":data:platform"))
    }
    sourceSets.androidMain.dependencies {
        // ActivityResultRegistry: the system permission dialog and the settings pages, awaited as results.
        implementation(libs.androidx.activity)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlinx.coroutinesTest)
    }
}
