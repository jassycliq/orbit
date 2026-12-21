package com.jassycliq.orbit.core.keyboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import com.slack.circuit.foundation.LocalRecordLifecycle
import com.slack.circuit.runtime.ExperimentalCircuitApi

/** The window's dispatcher, provided by [KeyboardShortcutsHost]; null where there's no keyboard host (tests). */
val LocalKeyCommands = staticCompositionLocalOf<KeyCommandDispatcher?> { null }

/** Where a handler sits: how deep, and what its scope leaves to the handlers above. */
@Immutable
private data class KeyScope(val depth: Int, val leftToParents: Set<KeyCommand>)

private val LocalKeyScope = staticCompositionLocalOf { KeyScope(depth = 0, leftToParents = emptySet()) }

/** False inside [KeyCommandsEnabled] content that is switched off. */
private val LocalKeyCommandsEnabled = compositionLocalOf { true }

/**
 * Takes keyboard [KeyCommand]s while [enabled] and this screen is the one on show (its Circuit record is active
 * and visible); return true from [onCommand] for the commands it handles. Handlers in [NestedKeyCommands] content
 * get commands before this one.
 */
@OptIn(ExperimentalCircuitApi::class)
@Composable
fun KeyCommandHandler(enabled: Boolean = true, onCommand: (KeyCommand) -> Boolean) {
    val dispatcher = LocalKeyCommands.current ?: return
    val scope = LocalKeyScope.current
    val lifecycle = LocalRecordLifecycle.current
    val showing = enabled && LocalKeyCommandsEnabled.current && lifecycle.isActive && lifecycle.isVisible
    val current by rememberUpdatedState(onCommand)
    val entry = remember(scope) { KeyCommandDispatcher.Entry(scope.depth, scope.leftToParents) { current(it) } }
    DisposableEffect(dispatcher, entry, showing) {
        if (showing) dispatcher.register(entry)
        onDispose { dispatcher.unregister(entry) }
    }
}

/**
 * Content whose [KeyCommandHandler]s go before the ones around it: the tab shell's screens, a feed's detail pane.
 * [leaveToParents] are commands the content never takes, so the handlers around it keep them (the list beside a
 * detail pane keeps moving its cursor while a post shows in the pane).
 */
@Composable
fun NestedKeyCommands(leaveToParents: Set<KeyCommand> = emptySet(), content: @Composable () -> Unit) {
    val parent = LocalKeyScope.current
    val scope = remember(parent, leaveToParents) { KeyScope(parent.depth + 1, parent.leftToParents + leaveToParents) }
    CompositionLocalProvider(LocalKeyScope provides scope, content = content)
}

/**
 * Turns off every [KeyCommandHandler] in [content] while [enabled] is false, for a screen that something else
 * covers and owns the keyboard for (the screen under an overlay). Its handlers can sit deeper than the cover's
 * (a tab's screens under the media viewer), so without this they'd take Escape and the arrows first.
 */
@Composable
fun KeyCommandsEnabled(enabled: Boolean, content: @Composable () -> Unit) {
    val outer = LocalKeyCommandsEnabled.current
    CompositionLocalProvider(LocalKeyCommandsEnabled provides (outer && enabled), content = content)
}

/** The list movement a detail pane leaves to the list beside it. */
val ListCommands: Set<KeyCommand> = setOf(KeyCommand.NextItem, KeyCommand.PreviousItem, KeyCommand.Open, KeyCommand.OpenMedia)
