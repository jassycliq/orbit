rootProject.name = "Orbit"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

includeBuild("build-logic")
// Kotlin compiler plugin with the repo's compile-time checks (orbit.compile-checks applies it).
includeBuild("build-logic/compile-checks")

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

// CI's test jobs share compile and test results through a Worker over a Cloudflare bucket (tools/build-cache), because
// GitHub's own cache keeps each PR's results from main. Without the address (local builds, forks, release builds) it's
// off, and a failing server only turns it off for that build. Only a build with the password (CI) stores results; one
// with just the address reads them, and what it runs in adds the sign-in (Claude's cloud environment does).
val sharedCacheUrl = providers.environmentVariable("ORBIT_BUILD_CACHE_URL").orNull.orEmpty()
val sharedCachePassword = providers.environmentVariable("ORBIT_BUILD_CACHE_PASSWORD").orNull.orEmpty()
if (sharedCacheUrl.isNotBlank()) {
    // Gradle only logs a wrong address and builds without the cache, which is easy to miss.
    require(sharedCacheUrl.startsWith("https://") && sharedCacheUrl.removeSuffix("/").endsWith("/cache")) {
        "ORBIT_BUILD_CACHE_URL must look like https://<worker address>/cache/"
    }
    val storesResults = sharedCachePassword.isNotBlank()
    buildCache {
        // Where results are stored there's one cache, so what GitHub restored on the runner never hides a result the
        // shared one is missing.
        local { isEnabled = !storesResults }
        remote<HttpBuildCache> {
            url = uri(sharedCacheUrl)
            isPush = storesResults
            if (storesResults) {
                credentials {
                    username = "gradle"
                    password = sharedCachePassword
                }
            }
        }
    }
}

include(":androidApp")
// Records :androidApp's baseline + startup profiles on a device (see README, "Release build").
include(":baselineprofile")
include(":desktopApp")
include(":shared")

include(":core:model")
include(":core:designsystem")
include(":core:navigation")
include(":core:keyboard")
include(":core:media")
include(":core:mediacache")
include(":core:coil-media3")
include(":core:coroutines")
include(":core:permissions")
include(":core:screenshots")

include(":data:platform")
include(":data:settings:api")
include(":data:settings:impl")
include(":data:settings:testing")
include(":data:auth:api")
include(":data:auth:impl")
include(":data:source:api")
include(":data:source:impl")
include(":data:source:testing")
include(":data:reddit:impl")
include(":data:lemmy:impl")
include(":data:imgur:api")
include(":data:imgur:impl")
include(":data:media:api")
include(":data:media:impl")
include(":data:diagnostics:api")
include(":data:diagnostics:impl")
include(":data:update:api")
include(":data:update:impl")
include(":data:applock:api")
include(":data:applock:impl")
include(":data:permissions:impl")

include(":feature:home")
include(":feature:home:screen")
include(":feature:feed")
include(":feature:feed:screen")
include(":feature:post")
include(":feature:post:screen")
include(":feature:composer")
include(":feature:composer:screen")
include(":feature:media")
include(":feature:media:screen")
include(":feature:inbox")
include(":feature:inbox:screen")
include(":feature:search")
include(":feature:search:screen")
include(":feature:communities")
include(":feature:communities:screen")
include(":feature:account")
include(":feature:account:screen")
include(":feature:profile")
include(":feature:profile:screen")
include(":feature:settings")
include(":feature:settings:screen")
include(":feature:link")
include(":feature:link:screen")
include(":feature:app")

// One dependency rule set for every module, including ones that skip the convention plugins (ModuleGraph in
// build-logic): only :shared may collect feature and data implementations. Applied through the settings
// lifecycle rather than the root project's subprojects {}, which Isolated Projects forbids.
gradle.lifecycle.beforeProject {
    if (path != ":") pluginManager.apply("orbit.module-graph")
}
