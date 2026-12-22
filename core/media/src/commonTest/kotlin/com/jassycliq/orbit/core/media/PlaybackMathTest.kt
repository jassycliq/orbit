package com.jassycliq.orbit.core.media

import kotlin.test.Test
import kotlin.test.assertEquals

class PlaybackMathTest {
    @Test
    fun formatsTimes() {
        assertEquals("0:00", formatPlaybackTime(0))
        assertEquals("0:09", formatPlaybackTime(9_999))
        assertEquals("1:05", formatPlaybackTime(65_000))
        assertEquals("1:02:03", formatPlaybackTime(3_723_000))
        assertEquals("0:00", formatPlaybackTime(-5))
    }

    @Test
    fun scrubSpansWholeVideoAcrossWidth() {
        assertEquals(30_000, scrubTarget(startMs = 10_000, dragPx = 200f, widthPx = 400f, durationMs = 40_000))
        assertEquals(0, scrubTarget(startMs = 10_000, dragPx = -400f, widthPx = 400f, durationMs = 40_000))
        assertEquals(40_000, scrubTarget(startMs = 10_000, dragPx = 4_000f, widthPx = 400f, durationMs = 40_000))
        assertEquals(10_000, scrubTarget(startMs = 10_000, dragPx = 50f, widthPx = 400f, durationMs = 0))
    }

    @Test
    fun theSidesSkipAndTheMiddleDoesNot() {
        assertEquals(SkipDirection.Back, skipDirection(x = 0f, width = 300f))
        assertEquals(null, skipDirection(x = 150f, width = 300f))
        assertEquals(SkipDirection.Forward, skipDirection(x = 200f, width = 300f))
        assertEquals(null, skipDirection(x = 0f, width = 0f))
    }

    @Test
    fun skipsStayInsideTheVideo() {
        assertEquals(30_000, skipTarget(20_000, SkipDirection.Forward, durationMs = 40_000))
        assertEquals(40_000, skipTarget(35_000, SkipDirection.Forward, durationMs = 40_000))
        assertEquals(0, skipTarget(4_000, SkipDirection.Back, durationMs = 40_000))
    }

    @Test
    fun labelsSpeedsAndHosts() {
        assertEquals("1×", speedLabel(1f))
        assertEquals("0.25×", speedLabel(0.25f))
        assertEquals("2×", speedLabel(2f))
        assertEquals("v.redd.it", hostOf("https://v.redd.it/abc/HLSPlaylist.m3u8?a=1"))
        assertEquals("imgur.com", hostOf("https://www.imgur.com/x.mp4"))
    }

    @Test
    fun playbackMemoryKeepsLatestPositions() {
        val memory = PlaybackMemory()
        memory.save("a", 1_000)
        memory.save("a", 2_000)
        assertEquals(2_000, memory.position("a"))
        assertEquals(0, memory.position("missing"))
        repeat(100) { memory.save("k$it", it.toLong()) }
        assertEquals(0, memory.position("a"))
        assertEquals(99, memory.position("k99"))
    }
}
