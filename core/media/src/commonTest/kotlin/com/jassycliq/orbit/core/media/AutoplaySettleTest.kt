package com.jassycliq.orbit.core.media

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class AutoplaySettleTest {
    @Test
    fun aFlingPastManyVideosStartsNoPlayerUntilTheListSettles() = runTest {
        val nearestMiddle = MutableStateFlow<String?>(null)
        val played = mutableListOf<String?>()
        val job = launch { nearestMiddle.settledAutoplay(settleMs = 250).collect { played += it } }
        runCurrent()
        // A fast fling: a different video takes the middle every 16 ms frame.
        for (i in 1..40) {
            nearestMiddle.value = "video$i"
            advanceTimeBy(16)
        }
        assertEquals(listOf<String?>(null), played)
        // The list comes to rest on the last one: it plays after the settle delay.
        advanceTimeBy(251)
        assertEquals(listOf(null, "video40"), played)
        job.cancel()
    }

    @Test
    fun thePlayingVideoStopsAsSoonAsAnotherTakesTheMiddle() = runTest {
        val nearestMiddle = MutableStateFlow<String?>("a")
        val played = mutableListOf<String?>()
        val job = launch { nearestMiddle.settledAutoplay(settleMs = 250).collect { played += it } }
        advanceTimeBy(251)
        assertEquals(listOf(null, "a"), played)
        nearestMiddle.value = "b"
        runCurrent()
        assertEquals(listOf(null, "a", null), played)
        advanceTimeBy(251)
        assertEquals(listOf(null, "a", null, "b"), played)
        job.cancel()
    }

    @Test
    fun scrollingTheVideoOutOfViewStopsIt() = runTest {
        val nearestMiddle = MutableStateFlow<String?>("a")
        val played = mutableListOf<String?>()
        val job = launch { nearestMiddle.settledAutoplay(settleMs = 250).collect { played += it } }
        advanceTimeBy(251)
        nearestMiddle.value = null
        runCurrent()
        assertEquals(listOf(null, "a", null), played)
        job.cancel()
    }
}
