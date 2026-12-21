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
    fun labelsSpeedsAndHosts() {
        assertEquals("Normal", speedLabel(1f))
        assertEquals("0.25×", speedLabel(0.25f))
        assertEquals("2×", speedLabel(2f))
        assertEquals("v.redd.it", hostOf("https://v.redd.it/abc/HLSPlaylist.m3u8?a=1"))
        assertEquals("imgur.com", hostOf("https://www.imgur.com/x.mp4"))
    }

    @Test
    fun playbackMemoryKeepsLatestPositions() {
        PlaybackMemory.save("a", 1_000)
        PlaybackMemory.save("a", 2_000)
        assertEquals(2_000, PlaybackMemory.position("a"))
        assertEquals(0, PlaybackMemory.position("missing"))
        repeat(100) { PlaybackMemory.save("k$it", it.toLong()) }
        assertEquals(0, PlaybackMemory.position("a"))
        assertEquals(99, PlaybackMemory.position("k99"))
    }
}
