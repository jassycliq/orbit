package com.jassycliq.orbit.data.permissions

import com.jassycliq.orbit.core.permissions.Permission

/**
 * The `<uses-permission>` names the platform checks for each [Permission], at runtime. The same names sit on the
 * entries as `@AndroidManifest` for the compile check; PermissionManifestTest keeps the two in step.
 */
internal val Permission.manifestName: String
    get() = when (this) {
        Permission.Biometric -> "android.permission.USE_BIOMETRIC" // not-ui-text: manifest permission
        Permission.InstallPackages -> "android.permission.REQUEST_INSTALL_PACKAGES" // not-ui-text: manifest permission
        Permission.SaveToGallery -> "android.permission.WRITE_EXTERNAL_STORAGE" // not-ui-text: manifest permission
        Permission.Notifications -> "android.permission.POST_NOTIFICATIONS" // not-ui-text: manifest permission
    }
