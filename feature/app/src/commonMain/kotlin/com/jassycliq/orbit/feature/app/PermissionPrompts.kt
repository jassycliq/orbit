package com.jassycliq.orbit.feature.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import com.jassycliq.orbit.core.designsystem.components.OrbitAlertDialog
import com.jassycliq.orbit.core.permissions.Permission
import com.jassycliq.orbit.core.permissions.PermissionPrompt
import com.jassycliq.orbit.core.permissions.Permissions
import com.jassycliq.orbit.core.permissions.PromptKind
import com.jassycliq.orbit.feature.app.resources.Res
import com.jassycliq.orbit.feature.app.resources.permission_biometric_rationale
import com.jassycliq.orbit.feature.app.resources.permission_biometric_settings
import com.jassycliq.orbit.feature.app.resources.permission_biometric_title
import com.jassycliq.orbit.feature.app.resources.permission_continue
import com.jassycliq.orbit.feature.app.resources.permission_gallery_rationale
import com.jassycliq.orbit.feature.app.resources.permission_gallery_settings
import com.jassycliq.orbit.feature.app.resources.permission_gallery_title
import com.jassycliq.orbit.feature.app.resources.permission_install_rationale
import com.jassycliq.orbit.feature.app.resources.permission_install_settings
import com.jassycliq.orbit.feature.app.resources.permission_install_title
import com.jassycliq.orbit.feature.app.resources.permission_not_now
import com.jassycliq.orbit.feature.app.resources.permission_notifications_rationale
import com.jassycliq.orbit.feature.app.resources.permission_notifications_settings
import com.jassycliq.orbit.feature.app.resources.permission_notifications_title
import com.jassycliq.orbit.feature.app.resources.permission_open_settings
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Shows the prompt a [Permissions.request] is waiting on, over whatever screen is up: why Orbit asks (then the
 * system dialog), or where to turn it on when the system won't ask (then Orbit's system settings page).
 */
@Composable
internal fun PermissionPrompts(permissions: Permissions) {
    val prompt = permissions.prompt.collectAsState().value ?: return
    PermissionPromptDialog(prompt)
}

@Composable
internal fun PermissionPromptDialog(prompt: PermissionPrompt) {
    val text = prompt.permission.texts()
    OrbitAlertDialog(
        title = stringResource(text.title),
        message = stringResource(if (prompt.kind == PromptKind.Rationale) text.rationale else text.settings),
        confirmLabel = stringResource(if (prompt.kind == PromptKind.Rationale) Res.string.permission_continue else Res.string.permission_open_settings),
        onConfirm = { prompt.answer(true) },
        onDismiss = { prompt.answer(false) },
        dismissLabel = stringResource(Res.string.permission_not_now),
    )
}

private class PromptTexts(val title: StringResource, val rationale: StringResource, val settings: StringResource)

private fun Permission.texts(): PromptTexts = when (this) {
    Permission.SaveToGallery -> PromptTexts(
        Res.string.permission_gallery_title,
        Res.string.permission_gallery_rationale,
        Res.string.permission_gallery_settings,
    )
    Permission.InstallPackages -> PromptTexts(
        Res.string.permission_install_title,
        Res.string.permission_install_rationale,
        Res.string.permission_install_settings,
    )
    Permission.Notifications -> PromptTexts(
        Res.string.permission_notifications_title,
        Res.string.permission_notifications_rationale,
        Res.string.permission_notifications_settings,
    )
    Permission.Biometric -> PromptTexts(
        Res.string.permission_biometric_title,
        Res.string.permission_biometric_rationale,
        Res.string.permission_biometric_settings,
    )
}
