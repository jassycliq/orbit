package com.jassycliq.orbit.core.permissions

/**
 * Something Orbit needs the system's leave for: a manifest permission (install-time, runtime or special access)
 * or a capability that also needs the device set up (biometrics). Every check and request goes through
 * [Permissions]; code outside :data:permissions:impl never calls the platform's permission APIs (the
 * `permissions` compile check fails the build if it does).
 *
 * [AndroidManifest] lists the `<uses-permission>` entries an entry needs. The module that passes the entry to
 * [Permissions] declares them in its own `src/androidMain/AndroidManifest.xml` (the manifest merger carries them
 * into the APK), and the `permissions` compile check fails the compile when it doesn't, so a permission can't be
 * used without being declared again (that's how the app lock crashed with USE_BIOMETRIC).
 *
 * Adding one: an entry here with its manifest names, its status/request in each platform's `Permissions`, and its
 * rationale text in :feature:app's PermissionPrompts.
 */
enum class Permission {
    /** Fingerprint, face or the screen lock through the system prompt (app lock). Install-time on Android. */
    @AndroidManifest("android.permission.USE_BIOMETRIC")
    Biometric,

    /** Installing Orbit's own updates (special access: Settings › Install unknown apps). */
    @AndroidManifest("android.permission.REQUEST_INSTALL_PACKAGES")
    InstallPackages,

    /** Saving media into the gallery. Only Android 9 asks (storage); Android 10+ writes through MediaStore freely. */
    @AndroidManifest("android.permission.WRITE_EXTERNAL_STORAGE")
    SaveToGallery,

    /** Posting notifications (runtime on Android 13+). */
    @AndroidManifest("android.permission.POST_NOTIFICATIONS")
    Notifications,
}

/**
 * The Android `<uses-permission>` names a [Permission] needs. Read by the `permissions` compile check, which
 * compares them with the calling module's manifest.
 */
@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class AndroidManifest(vararg val names: String)
