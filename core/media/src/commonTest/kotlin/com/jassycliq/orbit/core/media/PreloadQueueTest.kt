package com.jassycliq.orbit.core.media

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PreloadQueueTest {
    private val queue = PreloadQueue(maxRunning = 2)
    private val started = mutableListOf<String>()
    private val stopped = mutableListOf<String>()
    private val finishers = HashMap<String, () -> Unit>()

    private fun ask(key: String): VideoPreload = queue.enqueue(key) { done ->
        started += key
        finishers[key] = done
        val stop = { stopped += key }
        stop
    }

    @Test
    fun onlyTwoRunAtOnceInTheOrderAsked() {
        ask("a")
        ask("b")
        ask("c")
        assertEquals(listOf("a", "b"), started)
        assertEquals(listOf("c"), queue.waitingKeys)
    }

    @Test
    fun aFinishedPreloadStartsTheNext() {
        ask("a")
        ask("b")
        ask("c")
        finishers.getValue("a")()
        assertEquals(listOf("a", "b", "c"), started)
        assertEquals(listOf("b", "c"), queue.runningKeys)
    }

    @Test
    fun cancellingBeforeItsTurnNeverStartsIt() {
        ask("a")
        ask("b")
        ask("c").cancel()
        finishers.getValue("a")()
        assertEquals(listOf("a", "b"), started)
        assertTrue(queue.waitingKeys.isEmpty())
    }

    @Test
    fun cancellingARunningPreloadStopsItAndStartsTheNext() {
        val a = ask("a")
        ask("b")
        ask("c")
        a.cancel()
        assertEquals(listOf("a"), stopped)
        assertEquals(listOf("b", "c"), queue.runningKeys)
    }

    @Test
    fun theSameStreamSharesOneJobUntilEveryAskerLetsGo() {
        val row = ask("a")
        val pane = ask("a")
        assertEquals(listOf("a"), started)
        row.cancel()
        row.cancel()
        assertTrue(stopped.isEmpty(), "the pane still wants it")
        pane.cancel()
        assertEquals(listOf("a"), stopped)
    }

    @Test
    fun cancellingAFinishedPreloadDoesNothing() {
        val a = ask("a")
        finishers.getValue("a")()
        a.cancel()
        assertTrue(stopped.isEmpty())
    }
}
