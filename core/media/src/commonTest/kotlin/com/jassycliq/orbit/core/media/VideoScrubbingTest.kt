package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VideoScrubbingTest {
    @Test
    fun scrubToStartsScrubbingOnceAndSeeks() {
        val player = RecordingPlayer()
        player.scrubTo(1_000)
        player.scrubTo(2_000)
        assertTrue(player.isScrubbing)
        assertEquals(listOf(true), player.modes)
        assertEquals(listOf(1_000L, 2_000L), player.seeks)
    }

    @Test
    fun stopScrubbingEndsTheModeOnlyOnce() {
        val player = RecordingPlayer()
        player.stopScrubbing()
        player.startScrubbing()
        player.stopScrubbing()
        player.stopScrubbing()
        assertFalse(player.isScrubbing)
        assertEquals(listOf(true, false), player.modes)
    }

    private class RecordingPlayer : VideoPlayer() {
        val modes = mutableListOf<Boolean>()
        val seeks = mutableListOf<Long>()

        override fun updateScrubbingMode(enabled: Boolean) {
            modes += enabled
        }
        override fun seekTo(positionMs: Long) {
            seeks += positionMs
        }
        override fun play() = Unit
        override fun pause() = Unit
        override fun updateMuted(muted: Boolean) = Unit
        override fun updateSpeed(speed: Float) = Unit
        override fun updateLoop(loop: Boolean) = Unit
        override fun refresh() = Unit
        override fun release() = Unit

        @Composable
        override fun Surface(modifier: Modifier, contentScale: ContentScale, onDrawingChange: (Boolean) -> Unit) = Unit
    }
}
