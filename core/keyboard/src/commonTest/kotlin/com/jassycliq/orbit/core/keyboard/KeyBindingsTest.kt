package com.jassycliq.orbit.core.keyboard

import androidx.compose.ui.input.key.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class KeyBindingsTest {
    @Test
    fun mapsApollosKeys() {
        assertEquals(KeyCommand.NextItem, KeyBindings.commandFor(KeyChord(Key.J)))
        assertEquals(KeyCommand.PreviousItem, KeyBindings.commandFor(KeyChord(Key.DirectionUp)))
        assertEquals(KeyCommand.Open, KeyBindings.commandFor(KeyChord(Key.Enter)))
        assertEquals(KeyCommand.OpenMedia, KeyBindings.commandFor(KeyChord(Key.Enter, shift = true)))
        assertEquals(KeyCommand.Back, KeyBindings.commandFor(KeyChord(Key.LeftBracket, primary = true)))
        assertEquals(KeyCommand.Back, KeyBindings.commandFor(KeyChord(Key.Escape)))
        assertEquals(KeyCommand.Forward, KeyBindings.commandFor(KeyChord(Key.DirectionRight, alt = true)))
        assertEquals(KeyCommand.JumpBar, KeyBindings.commandFor(KeyChord(Key.K, primary = true)))
        assertEquals(KeyCommand.FindInComments, KeyBindings.commandFor(KeyChord(Key.F, primary = true)))
        assertEquals(KeyCommand.SelectTab(2), KeyBindings.commandFor(KeyChord(Key.Three, primary = true)))
    }

    @Test
    fun unboundChordsDoNothing() {
        assertNull(KeyBindings.commandFor(KeyChord(Key.J, primary = true)))
        assertNull(KeyBindings.commandFor(KeyChord(Key.Escape, primary = true)))
    }

    @Test
    fun everyChordMapsToOneCommand() {
        val chords = KeyBindings.all.flatMap { it.second }
        assertEquals(chords.size, chords.toSet().size)
    }
}
