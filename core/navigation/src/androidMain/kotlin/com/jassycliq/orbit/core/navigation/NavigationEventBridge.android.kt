package com.jassycliq.orbit.core.navigation

import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedCallback
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

/**
 * Bridges the platform back gesture into Circuit's `androidx.navigationevent` system. Creates a
 * [NavigationEventDispatcher], feeds it from the host's [OnBackPressedDispatcher], and publishes it
 * via [LocalNavigationEventDispatcherOwner] so Circuit's navigator
 * (`rememberCircuitNavigator(enableBackHandler = true)`) enables.
 *
 * We deliberately go through [OnBackPressedDispatcher] (not the raw `OnBackInvokedDispatcher`): the
 * activity already owns a single platform back registration, so routing through it avoids a duel
 * between two same-priority callbacks (which silently swallowed back without popping). Our callback
 * is enabled only while Circuit has an enabled handler, so at the root back falls through to the OS
 * (exits). Forwarding the start/progress/cancel events drives Android's predictive-back animation.
 */
@Composable
actual fun ProvideNavigationBackDispatcher(content: @Composable () -> Unit) {
    // A future androidx.activity may publish the owner itself — if so, don't double-register.
    if (LocalNavigationEventDispatcherOwner.current != null) {
        content()
        return
    }
    val onBackPressedDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val owner = remember {
        object : NavigationEventDispatcherOwner {
            override val navigationEventDispatcher = NavigationEventDispatcher()
        }
    }

    if (onBackPressedDispatcher != null) {
        DisposableEffect(owner, onBackPressedDispatcher) {
            val input = OnBackPressedNavInput(onBackPressedDispatcher)
            owner.navigationEventDispatcher.addInput(input)
            onDispose { owner.navigationEventDispatcher.removeInput(input) }
        }
    }

    CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner) {
        content()
    }
}

/**
 * Feeds a [NavigationEventDispatcher] from the activity's [OnBackPressedDispatcher]. The callback is
 * enabled only when the dispatcher has an enabled handler (Circuit not at the root), so back falls
 * through to the OS otherwise. Predictive start/progress/cancel are forwarded so the gesture
 * animates; completion pops.
 */
private class OnBackPressedNavInput(dispatcher: OnBackPressedDispatcher) : NavigationEventInput() {
    private val callback = object : OnBackPressedCallback(enabled = false) {
        override fun handleOnBackStarted(backEvent: BackEventCompat) {
            dispatchOnBackStarted(backEvent.toNavigationEvent())
        }

        override fun handleOnBackProgressed(backEvent: BackEventCompat) {
            dispatchOnBackProgressed(backEvent.toNavigationEvent())
        }

        override fun handleOnBackPressed() {
            dispatchOnBackCompleted()
        }

        override fun handleOnBackCancelled() {
            dispatchOnBackCancelled()
        }
    }

    init {
        dispatcher.addCallback(callback)
    }

    override fun onHasEnabledHandlersChanged(hasEnabledHandlers: Boolean) {
        callback.isEnabled = hasEnabledHandlers
    }

    override fun onRemoved() {
        callback.remove()
    }
}
