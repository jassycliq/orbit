package com.jassycliq.orbit.core.keyboard

import androidx.compose.runtime.Stable

/**
 * Hands each [KeyCommand] to the handlers that are on show, deepest first: a screen inside the tab shell before
 * the shell, a post in a feed's detail pane before the feed, and the app's fallback last. Among handlers at the
 * same depth the newest wins. A handler returns true when it took the command; false lets it fall through.
 */
@Stable
class KeyCommandDispatcher {
    private val entries = mutableListOf<Entry>()
    private var registered = 0L

    /**
     * A registration. [leftToParents] are commands this handler's scope leaves to the handlers above it (a detail
     * pane leaves list movement to the list beside it).
     */
    class Entry(
        internal val depth: Int,
        internal val leftToParents: Set<KeyCommand>,
        internal val handle: (KeyCommand) -> Boolean,
    ) {
        internal var order = 0L
    }

    fun register(entry: Entry) {
        entries.remove(entry)
        entry.order = registered++
        entries.add(entry)
    }

    fun unregister(entry: Entry) {
        entries.remove(entry)
    }

    /** Offers [command] to the handlers in turn; true when one took it. */
    fun dispatch(command: KeyCommand): Boolean = entries
        .sortedWith(compareByDescending<Entry> { it.depth }.thenByDescending { it.order })
        .any { command !in it.leftToParents && it.handle(command) }
}
