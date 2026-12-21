package com.jassycliq.orbit.core.permissions

// The framework's model as the real :core:permissions declares it, compiled to class files so the rule reads the
// annotation from a dependency like it does in the app.
enum class Permission {
    @AndroidManifest("android.permission.USE_BIOMETRIC")
    Biometric,

    @AndroidManifest("android.permission.A", "android.permission.B")
    Both,
}

@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class AndroidManifest(vararg val names: String)

interface Permissions {
    fun status(permission: Permission): Int
}
