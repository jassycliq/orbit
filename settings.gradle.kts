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

include(":androidApp")
include(":desktopApp")
include(":shared")
include(":screenshot-tests")

include(":core:model")
include(":core:designsystem")
include(":core:navigation")
include(":core:media")
include(":core:coroutines")

include(":data:platform")
include(":data:settings:api")
include(":data:settings:impl")
include(":data:auth:api")
include(":data:auth:impl")
include(":data:source:api")
include(":data:reddit:impl")
include(":data:imgur:api")
include(":data:imgur:impl")
include(":data:media:api")
include(":data:media:impl")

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
include(":feature:account")
include(":feature:account:screen")
include(":feature:profile")
include(":feature:profile:screen")
include(":feature:settings")
include(":feature:settings:screen")
include(":feature:link")
include(":feature:link:screen")
include(":feature:app")
