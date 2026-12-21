// Video for Coil, played by Media3: stills come from Media3's FrameExtractor through whatever MediaSource.Factory
// the caller plays with (so they share its cache), and one surface per player moves between the views that show it.
// A standalone library: it depends on no other project module and on nothing about Orbit, so it could be published
// as it is. It contributes no DI bindings; the app side builds the pieces and binds them.
// Android only for now: elsewhere AsyncMedia is Coil's AsyncImage, and videos have no still.
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget

plugins {
    id("orbit.compose")
}

kotlin {
    // Robolectric tests for the surface hand-over (SurfaceTexture, TextureView): testAndroidHostTest.
    extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
        withHostTest {
            // The Compose test's activity comes from a library manifest.
            isIncludeAndroidResources = true
        }
    }
    sourceSets.commonMain.dependencies {
        api(libs.coil.compose)
    }
    sourceSets.androidMain.dependencies {
        api(libs.media3.exoplayer)
        implementation(libs.media3.uiCompose)
        implementation(libs.media3.inspectorFrame)
        implementation(libs.kotlinx.coroutinesCore)
    }
    sourceSets.getByName("androidHostTest").dependencies {
        implementation(libs.junit)
        implementation(libs.robolectric)
        implementation(libs.androidx.compose.uiTestJunit4)
        implementation(libs.androidx.compose.uiTestManifest)
    }
}
