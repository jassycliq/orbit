package com.jassycliq.orbit.core.permissions

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Orbit's permissions, injected (AppScope). Platform permission APIs are only called behind this interface, and
 * nothing here throws into callers: an unexpected platform failure reads as [PermissionStatus.Unavailable].
 */
interface Permissions {
    /** Where [permission] stands now. Cheap; safe from any thread. */
    fun status(permission: Permission): PermissionStatus

    /** [status], re-read whenever Orbit comes back to the foreground (the user may have changed it in Settings). */
    fun observe(permission: Permission): Flow<PermissionStatus>

    /**
     * Asks for [permission] if it isn't granted yet and suspends until the user answers. Shows Orbit's rationale
     * first when the system suggests one, the system dialog when it can, and an offer to open the app's settings
     * page when it can't (denied for good, special access). Returns the status afterwards; never throws.
     * Callable from any coroutine (presenter, app scope): the prompts appear over whatever is on screen.
     */
    suspend fun request(permission: Permission): PermissionStatus

    /** The prompt waiting for the user, shown by the app's PermissionPrompts host; null when none. */
    val prompt: StateFlow<PermissionPrompt?>
}

/** Orbit's own explanation before (or instead of) the system's dialog. */
data class PermissionPrompt(
    val permission: Permission,
    val kind: PromptKind,
    /** The user's answer: true to go on (system dialog or settings page), false to back out. */
    val answer: (Boolean) -> Unit,
)

enum class PromptKind {
    /** Why Orbit asks; going on shows the system dialog. */
    Rationale,

    /** The system won't ask again (or never asks); going on opens Orbit's page in system settings. */
    OpenSettings,
}
