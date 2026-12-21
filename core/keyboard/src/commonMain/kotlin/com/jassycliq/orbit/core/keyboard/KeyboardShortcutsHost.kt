package com.jassycliq.orbit.core.keyboard

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type

/**
 * The window's keyboard root. It holds focus whenever nothing inside does (so a hardware keyboard reaches the app
 * without tapping a field first), turns key presses that nothing inside took into [KeyCommand]s and offers them to
 * [dispatcher]. Text fields take the keys they type or move the caret with before they bubble up here, so typing
 * J or an arrow in a field never moves a list; Tab still moves focus. It has no semantics of its own, so TalkBack
 * doesn't see it.
 */
@Composable
fun KeyboardShortcutsHost(
    dispatcher: KeyCommandDispatcher,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val focus = remember { FocusRequester() }
    var hasFocus by remember { mutableStateOf(false) }
    Box(
        modifier
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val command = KeyBindings.commandFor(event.toChord()) ?: return@onKeyEvent false
                dispatcher.dispatch(command)
            }
            .focusRequester(focus)
            .onFocusChanged { hasFocus = it.hasFocus }
            .focusTarget(),
    ) {
        CompositionLocalProvider(LocalKeyCommands provides dispatcher, content = content)
    }
    // Take focus back when it leaves the window's content (a field closed), so shortcuts keep working.
    LaunchedEffect(hasFocus) {
        if (!hasFocus) focus.requestFocus()
    }
}
