import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.artifacts.VersionCatalogsExtension

// Roborazzi screenshot tests owned by the module they cover. Apply it next to orbit.feature (or orbit.compose)
// and put tests in src/androidHostTest/kotlin, goldens in src/androidHostTest/screenshots. Tests extend
// ScreenshotTest and call snapshot()/screenSnapshot() from :core:screenshots. They render with Robolectric
// (native graphics, no emulator), so a change to one feature only re-runs that feature's screenshots.
//
//   ./gradlew verifyRoborazziAndroidHostTest                # every module
//   ./gradlew :feature:feed:verifyRoborazziAndroidHostTest  # one module
//   ./gradlew :feature:feed:recordRoborazziAndroidHostTest  # accept a change: rewrite that module's goldens
//   ./gradlew :feature:feed:compareRoborazziAndroidHostTest # write *_compare.png diffs without failing
plugins {
    id("orbit.kmp.library")
    // Tests are composables; modules without UI of their own (:shared) need the compiler plugin for them.
    id("org.jetbrains.kotlin.plugin.compose")
    id("io.github.takahirom.roborazzi")
}

val libs = the<VersionCatalogsExtension>().named("libs")

kotlin {
    extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
        withHostTest {
            isIncludeAndroidResources = true
        }
    }
    sourceSets.getByName("androidHostTest").dependencies {
        implementation(project(":core:screenshots"))
        implementation(libs.findLibrary("compose-material-icons-core").get())
    }
}

tasks.withType<Test>().matching { it.name == "testAndroidHostTest" }.configureEach {
    // androidHostTest also compiles commonTest, whose tests already run on the JVM (jvmTest); here only the
    // screenshot classes run. Name screenshot test classes <Thing>Screenshots.
    filter {
        includeTestsMatching("*Screenshots")
        isFailOnNoMatchingTests = false
    }
    systemProperty("robolectric.pixelCopyRenderMode", "hardware")
    maxHeapSize = "4g"
}

// CI runs the screenshots on two runners, one `verifyScreenshotsShard<n>` each. The first takes :shared, which compiles
// the whole app, and the modules below; every other module, new ones too, lands in the second. Rebalance here when one
// runner takes much longer than the other.
val firstShard = setOf(":shared", ":feature:app", ":feature:home", ":feature:media")
val shard = if (path in firstShard) 1 else 2
tasks.register("verifyScreenshotsShard$shard") {
    group = "verification"
    description = "Verifies this module's screenshots as part of CI's shard $shard."
    dependsOn("verifyRoborazziAndroidHostTest")
}

roborazzi {
    outputDir.set(file("src/androidHostTest/screenshots"))
}
