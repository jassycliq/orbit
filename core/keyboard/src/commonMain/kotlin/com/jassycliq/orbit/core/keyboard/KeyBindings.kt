package com.jassycliq.orbit.core.keyboard

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key

/**
 * A key with its modifiers. [primary] is Ctrl, or ⌘ (Meta) on a Mac or an iPad-style keyboard, so either
 * works everywhere.
 */
data class KeyChord(
    val key: Key,
    val primary: Boolean = false,
    val shift: Boolean = false,
    val alt: Boolean = false,
)

/** The chord this key event spells. */
fun KeyEvent.toChord(): KeyChord = KeyChord(key, primary = isCtrlPressed || isMetaPressed, shift = isShiftPressed, alt = isAltPressed)

/**
 * Which keys trigger which [KeyCommand]. Arrows and J/K move the cursor, Return opens, Alt+arrows or Ctrl+[ / ]
 * go back and forward like a browser (plain ← / → too, mirroring the back and forward swipes; Escape goes back),
 * and Ctrl+1–5 pick a tab.
 * The first chord of each command is the one the shortcuts sheet shows first.
 */
object KeyBindings {
    /** How many tabs Ctrl+number can reach. */
    const val TAB_KEYS = 5

    private val tabKeys = listOf(Key.One, Key.Two, Key.Three, Key.Four, Key.Five)

    val all: List<Pair<KeyCommand, List<KeyChord>>> = listOf(
        KeyCommand.NextItem to listOf(KeyChord(Key.DirectionDown), KeyChord(Key.J)),
        KeyCommand.PreviousItem to listOf(KeyChord(Key.DirectionUp), KeyChord(Key.K)),
        KeyCommand.Open to listOf(KeyChord(Key.Enter), KeyChord(Key.NumPadEnter), KeyChord(Key.O)),
        KeyCommand.OpenMedia to listOf(KeyChord(Key.M), KeyChord(Key.Enter, shift = true)),
        KeyCommand.Back to listOf(
            KeyChord(Key.Escape),
            KeyChord(Key.DirectionLeft, alt = true),
            KeyChord(Key.LeftBracket, primary = true),
            KeyChord(Key.DirectionLeft),
        ),
        KeyCommand.Forward to listOf(
            KeyChord(Key.DirectionRight, alt = true),
            KeyChord(Key.RightBracket, primary = true),
            KeyChord(Key.DirectionRight),
        ),
        KeyCommand.PageDown to listOf(KeyChord(Key.PageDown), KeyChord(Key.Spacebar)),
        KeyCommand.PageUp to listOf(KeyChord(Key.PageUp), KeyChord(Key.Spacebar, shift = true)),
        KeyCommand.ScrollToTop to listOf(KeyChord(Key.MoveHome), KeyChord(Key.DirectionUp, primary = true)),
        KeyCommand.ScrollToBottom to listOf(KeyChord(Key.MoveEnd), KeyChord(Key.DirectionDown, primary = true)),
        KeyCommand.JumpBar to listOf(KeyChord(Key.K, primary = true)),
        KeyCommand.FindInComments to listOf(KeyChord(Key.F, primary = true), KeyChord(Key.Slash)),
        KeyCommand.Refresh to listOf(KeyChord(Key.R, primary = true), KeyChord(Key.F5)),
        KeyCommand.ShowShortcuts to listOf(KeyChord(Key.Slash, primary = true), KeyChord(Key.Slash, shift = true)),
    ) + tabKeys.mapIndexed { index, key -> KeyCommand.SelectTab(index) to listOf(KeyChord(key, primary = true)) }

    private val byChord: Map<KeyChord, KeyCommand> = buildMap {
        all.forEach { (command, chords) -> chords.forEach { put(it, command) } }
    }

    /** The command [chord] triggers, if any. */
    fun commandFor(chord: KeyChord): KeyCommand? = byChord[chord]
}
