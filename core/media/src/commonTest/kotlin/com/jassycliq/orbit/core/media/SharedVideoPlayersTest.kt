package com.jassycliq.orbit.core.media

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SharedVideoPlayersTest {
    private val memory = PlaybackMemory()
    private val preloads = mutableListOf<Pair<String, Long>>()
    private val engine = object : VideoEngine {
        override fun createPlayer(source: VideoSource, loop: Boolean, muted: Boolean, startPositionMs: Long): VideoPlayer =
            FakePlayer(startPositionMs).also { built += it }

        override fun preload(source: VideoSource, startPositionMs: Long): VideoPreload {
            preloads += source.key to startPositionMs
            return VideoPreload.None
        }
    }
    private val players = SharedVideoPlayers(memory, engine)
    private val built = mutableListOf<FakePlayer>()

    private fun lease(key: String = "clip"): SharedVideo =
        players.lease(key) { start -> FakePlayer(start).also { built += it } }

    /** What Compose does with a remembered lease: the view joins, then later leaves. */
    private fun show(key: String = "clip"): SharedVideo = lease(key).also { it.onRemembered() }

    @Test
    fun viewsOfTheSameStreamShareOnePlayer() {
        val feed = show()
        val viewer = show()
        assertSame(feed.player, viewer.player)
        assertEquals(1, built.size)
        assertEquals(1, players.liveCount)
    }

    @Test
    fun differentStreamsGetTheirOwnPlayers() {
        val a = show("a")
        val b = show("b")
        assertTrue(a.player !== b.player)
        assertTrue(a.isOwner && b.isOwner)
        assertEquals(2, players.liveCount)
    }

    @Test
    fun theViewOnTopOwnsThePlayerAndHandsItBack() {
        val feed = show()
        assertTrue(feed.isOwner)
        val viewer = show()
        assertTrue(viewer.isOwner)
        assertFalse(feed.isOwner)

        viewer.onForgotten()
        assertTrue(feed.isOwner)
        assertFalse(viewer.isOwner)
        assertFalse(built.single().released, "the feed still shows it")
    }

    @Test
    fun aLeaseOwnsNothingUntilItIsRemembered() {
        val feed = show()
        val pending = lease()
        assertTrue(feed.isOwner)
        assertFalse(pending.isOwner)
        pending.onAbandoned()
        assertTrue(feed.isOwner)
        assertEquals(1, players.liveCount)
    }

    @Test
    fun theFeedLeavingWhileTheViewerIsOpenKeepsPlaying() {
        val feed = show()
        val viewer = show()
        feed.onForgotten()
        assertTrue(viewer.isOwner)
        assertFalse(built.single().released)
    }

    @Test
    fun theLastViewReleasesThePlayerAndRemembersWhereItWas() {
        val feed = show()
        val viewer = show()
        built.single().position = 4_200
        viewer.onForgotten()
        feed.onForgotten()
        assertTrue(built.single().released)
        assertEquals(0, players.liveCount)
        assertEquals(4_200, memory.position("clip"))

        // Scrolling back to it builds a new player that starts from there.
        val again = show()
        assertEquals(2, built.size)
        assertEquals(4_200, again.player.positionMs)
    }

    @Test
    fun givingBackTwiceIsHarmless() {
        val feed = show()
        val viewer = show()
        viewer.onForgotten()
        viewer.onForgotten()
        assertTrue(feed.isOwner)
        assertFalse(built.single().released)
    }

    @Test
    fun preloadingStartsWhereAPlayerWouldStart() {
        memory.save("clip", 3_000)
        players.preload(VideoSource("clip"))
        assertEquals(listOf("clip" to 3_000L), preloads)
    }

    @Test
    fun aStreamWithALivePlayerIsNotPreloaded() {
        val feed = players.lease(VideoSource("clip"), loop = true, muted = true).also { it.onRemembered() }
        players.preload(VideoSource("clip"))
        assertTrue(preloads.isEmpty())
        feed.onForgotten()
        players.preload(VideoSource("clip"))
        assertEquals(1, preloads.size)
    }

    private class FakePlayer(start: Long) : VideoPlayer() {
        var released = false
        var position = start

        init {
            positionMs = start
        }

        override fun play() = Unit
        override fun pause() = Unit
        override fun updateMuted(muted: Boolean) = Unit
        override fun seekTo(positionMs: Long) = Unit
        override fun updateSpeed(speed: Float) = Unit
        override fun updateLoop(loop: Boolean) = Unit
        override fun refresh() {
            positionMs = position
        }
        override fun release() {
            released = true
        }
    }
}
