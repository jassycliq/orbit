package com.jassycliq.orbit.core.keyboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

/**
 * A back press from the keyboard, sent through the same back dispatcher as the system back gesture so every
 * screen's back handling (closing Find in Comments, a guarded composer, popping the stack) applies. Returns a
 * function that sends one back press and says whether anything was listening; false where there's no back
 * dispatcher or no screen takes back right now (desktop's root stack), so the caller can pop instead.
 */
@Composable
fun rememberKeyboardBack(): () -> Boolean {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    val input = remember { KeyboardBackInput() }
    DisposableEffect(dispatcher, input) {
        dispatcher?.addInput(input)
        onDispose { dispatcher?.removeInput(input) }
    }
    return remember(input) { { input.back() } }
}

private class KeyboardBackInput : NavigationEventInput() {
    private var added = false
    private var listening = false

    override fun onAdded(dispatcher: NavigationEventDispatcher) {
        added = true
    }

    override fun onRemoved() {
        added = false
    }

    override fun onHasEnabledHandlersChanged(hasEnabledHandlers: Boolean) {
        listening = hasEnabledHandlers
    }

    fun back(): Boolean {
        if (!added || !listening) return false
        dispatchOnBackCompleted()
        return true
    }
}
