package com.jassycliq.orbit.data.permissions

import com.jassycliq.orbit.core.permissions.Permission
import com.jassycliq.orbit.core.permissions.PermissionPrompt
import com.jassycliq.orbit.core.permissions.PromptKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Hands Orbit's own permission prompts to the UI host (PermissionPrompts in :feature:app) and waits for the
 * answer. One prompt at a time; the caller serializes requests.
 */
internal class PromptHost {
    private val current = MutableStateFlow<PermissionPrompt?>(null)
    val prompt: StateFlow<PermissionPrompt?> = current.asStateFlow()

    /** Shows [kind] for [permission] and returns whether the user chose to go on. Cancelling takes it down. */
    suspend fun ask(permission: Permission, kind: PromptKind): Boolean = suspendCancellableCoroutine { continuation ->
        lateinit var shown: PermissionPrompt
        shown = PermissionPrompt(permission, kind, answer = { goOn ->
            current.compareAndSet(shown, null)
            if (continuation.isActive) continuation.resume(goOn)
        })
        continuation.invokeOnCancellation { current.compareAndSet(shown, null) }
        current.value = shown
    }
}
