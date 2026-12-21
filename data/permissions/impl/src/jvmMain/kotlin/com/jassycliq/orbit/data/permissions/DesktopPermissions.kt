package com.jassycliq.orbit.data.permissions

import com.jassycliq.orbit.core.permissions.Permission
import com.jassycliq.orbit.core.permissions.PermissionPrompt
import com.jassycliq.orbit.core.permissions.PermissionStatus
import com.jassycliq.orbit.core.permissions.Permissions
import com.jassycliq.orbit.core.permissions.UnavailableReason
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf

/** Desktop asks for nothing: saving to ~/Pictures just works, and there's no biometric prompt, installer or notifier. */
@ContributesBinding(AppScope::class)
internal class DesktopPermissions : Permissions {
    override fun status(permission: Permission): PermissionStatus = when (permission) {
        Permission.SaveToGallery -> PermissionStatus.Granted
        Permission.Biometric, Permission.InstallPackages, Permission.Notifications ->
            PermissionStatus.Unavailable(UnavailableReason.Unsupported)
    }

    override fun observe(permission: Permission): Flow<PermissionStatus> = flowOf(status(permission))

    override suspend fun request(permission: Permission): PermissionStatus = status(permission)

    override val prompt: StateFlow<PermissionPrompt?> = MutableStateFlow(null)
}
