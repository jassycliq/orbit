// The app's one way to ask about and request permissions and permission-gated capabilities: the `Permission`
// model, the injected `Permissions` service and the prompts its host shows. Types only, no platform code and no
// Compose, so data impls, core:media and features all compile against it cheaply. The Android/desktop
// implementation is :data:permissions:impl; the prompt host is PermissionPrompts in :feature:app.
// Lives in core (not data:api) because :core:media's saver requests Permission.SaveToGallery itself.
plugins {
    id("orbit.kmp.library")
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(libs.kotlinx.coroutinesCore)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.kotlinx.coroutinesTest)
    }
}
