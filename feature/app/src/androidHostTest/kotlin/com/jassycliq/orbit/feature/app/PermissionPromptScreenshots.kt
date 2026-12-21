package com.jassycliq.orbit.feature.app

import com.jassycliq.orbit.core.permissions.Permission
import com.jassycliq.orbit.core.permissions.PermissionPrompt
import com.jassycliq.orbit.core.permissions.PromptKind
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import org.junit.Test

class PermissionPromptScreenshots : ScreenshotTest() {
    private fun prompt(permission: Permission, kind: PromptKind) = PermissionPrompt(permission, kind, answer = { })

    /** Android 9 asking for storage before the first save. */
    @Test
    fun galleryRationale() = snapshot(
        "permission_gallery_rationale",
        content = { PermissionPromptDialog(prompt(Permission.SaveToGallery, PromptKind.Rationale)) },
    )

    /** Storage denied for good: the way to Orbit's system settings page. */
    @Test
    fun gallerySettingsDark() = snapshot(
        "permission_gallery_settings_dark",
        dark = true,
        content = { PermissionPromptDialog(prompt(Permission.SaveToGallery, PromptKind.OpenSettings)) },
    )

    /** Before an update downloads, when Install unknown apps is off. */
    @Test
    fun installSettings() = snapshot(
        "permission_install_settings",
        content = { PermissionPromptDialog(prompt(Permission.InstallPackages, PromptKind.OpenSettings)) },
    )
}
