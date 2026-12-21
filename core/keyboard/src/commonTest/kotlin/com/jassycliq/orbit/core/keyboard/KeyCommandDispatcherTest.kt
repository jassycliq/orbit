package com.jassycliq.orbit.core.keyboard

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KeyCommandDispatcherTest {
    private val log = mutableListOf<String>()

    private fun entry(name: String, depth: Int, takes: Set<KeyCommand>, leftToParents: Set<KeyCommand> = emptySet()) =
        KeyCommandDispatcher.Entry(depth, leftToParents) { command ->
            (command in takes).also { if (it) log += name }
        }

    @Test
    fun deeperHandlersGoFirst() {
        val dispatcher = KeyCommandDispatcher()
        dispatcher.register(entry("child", depth = 1, takes = setOf(KeyCommand.NextItem)))
        dispatcher.register(entry("shell", depth = 0, takes = setOf(KeyCommand.NextItem, KeyCommand.Forward)))
        assertTrue(dispatcher.dispatch(KeyCommand.NextItem))
        assertTrue(dispatcher.dispatch(KeyCommand.Forward))
        assertEquals(listOf("child", "shell"), log)
    }

    @Test
    fun newestWinsAtTheSameDepth() {
        val dispatcher = KeyCommandDispatcher()
        dispatcher.register(entry("old", depth = 0, takes = setOf(KeyCommand.Open)))
        dispatcher.register(entry("new", depth = 0, takes = setOf(KeyCommand.Open)))
        dispatcher.dispatch(KeyCommand.Open)
        assertEquals(listOf("new"), log)
    }

    @Test
    fun leftCommandsSkipTheNestedHandler() {
        val dispatcher = KeyCommandDispatcher()
        dispatcher.register(entry("list", depth = 1, takes = setOf(KeyCommand.NextItem)))
        dispatcher.register(entry("pane", depth = 2, takes = setOf(KeyCommand.NextItem, KeyCommand.PageDown), leftToParents = ListCommands))
        dispatcher.dispatch(KeyCommand.NextItem)
        dispatcher.dispatch(KeyCommand.PageDown)
        assertEquals(listOf("list", "pane"), log)
    }

    @Test
    fun unregisteredHandlersAreSkipped() {
        val dispatcher = KeyCommandDispatcher()
        val gone = entry("gone", depth = 3, takes = setOf(KeyCommand.Refresh))
        dispatcher.register(gone)
        dispatcher.unregister(gone)
        assertFalse(dispatcher.dispatch(KeyCommand.Refresh))
    }
}
