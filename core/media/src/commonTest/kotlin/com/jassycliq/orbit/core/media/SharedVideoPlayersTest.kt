package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.colorspace.ColorSpace
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.layout.ContentScale
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.MediaHost
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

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
    private val players = SharedVideoPlayers(memory, engine, HostedVideoLookup { media -> VideoSource("https://host/${media.id}.mp4", isGif = true) })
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

    // Pressing a thumbnail builds the player; the viewer that opens borrows that one.
    @Test
    fun aWarmedPlayerIsTheOneTheViewerGets() {
        val hold = players.warm(VideoSource("clip"))
        val viewer = players.lease(VideoSource("clip"), loop = true, muted = false).also { it.onRemembered() }
        assertEquals(1, built.size)
        assertTrue(viewer.isOwner)
        hold.cancel()
        assertFalse(built.single().released, "the viewer shows it")
        viewer.onForgotten()
        assertTrue(built.single().released)
    }

    @Test
    fun aWarmedPlayerNobodyTakesIsReleasedOnce() {
        val hold = players.warm(VideoSource("clip"))
        hold.cancel()
        hold.cancel()
        assertTrue(built.single().released)
        assertEquals(0, players.liveCount)
    }

    @Test
    fun aWarmHoldNeverTakesTheVideoFromItsView() {
        val feed = show()
        val hold = players.warm(VideoSource("clip"))
        val viewer = show()
        viewer.onForgotten()
        assertTrue(feed.isOwner)
        hold.cancel()
        assertTrue(feed.isOwner)
    }

    // A flight carries the frame the video was on, until the video plays in its new place.
    @Test
    fun handingOverKeepsTheFrameUntilTheVideoLands() {
        show()
        val frame = FakeFrame
        built.single().frame = frame
        assertNull(players.still("clip"))
        show()
        assertSame(frame, players.still("clip"))
        players.clearStill("clip")
        assertNull(players.still("clip"))
    }

    // Jose: going back, the thumbnail should be the frame the video was on, not the poster.
    @Test
    fun aVideoLeavesItsLastFrameOnItsThumbnail() {
        val viewer = show()
        built.single().frame = FakeFrame
        viewer.onForgotten()
        assertSame(FakeFrame, players.still("clip"))
        // Opening it again starts from that frame; it goes once the video plays.
        show()
        assertSame(FakeFrame, players.still("clip"))
        players.clearStill("clip")
        assertNull(players.still("clip"))
    }

    // Jose: the thumbnail flashed the original picture. Compose announces a write made while a view goes away only
    // after that frame has drawn, so the poster drew itself without the frame once.
    @Test
    fun postersHearOfAFrameBeforeTheyDraw() {
        val row = show()
        built.single().frame = FakeFrame
        Snapshot.sendApplyNotifications()
        var heard = 0
        val observer = Snapshot.registerApplyObserver { _, _ -> heard++ }
        try {
            players.captureStill("clip")
            assertEquals(1, heard, "a move starts")
            players.clearStill("clip")
            Snapshot.sendApplyNotifications()
            heard = 0
            row.onForgotten()
            assertEquals(1, heard, "the last view is gone")
        } finally {
            observer.dispose()
        }
    }

    // Copying a frame at once stalls the scroll that took the row away; only a view taking over needs it that soon.
    @Test
    fun aRowScrollingAwayCopiesNothingOnTheSpot() {
        val row = show()
        val player = built.single().apply { frame = FakeFrame }
        player.detachView()
        assertEquals(0, player.captures)
        val viewer = show()
        assertEquals(1, player.captures, "handed over")
        players.clearStill("clip")
        player.detachView()
        assertEquals(2, player.captures, "the row takes over")
        viewer.onForgotten()
        row.onForgotten()
    }

    @Test
    fun aFrameThatArrivesLateIsOnlyForAVideoStillGone() {
        val row = show()
        val gone = built.single().apply { retiresLater = true }
        row.onForgotten()
        assertNull(players.still("clip"))
        show()
        gone.lastFrame?.invoke(FakeFrame)
        assertNull(players.still("clip"), "back on show")

        val other = show("other")
        val otherPlayer = built.last().apply { retiresLater = true }
        other.onForgotten()
        otherPlayer.lastFrame?.invoke(FakeFrame)
        assertSame(FakeFrame, players.still("other"))
    }

    // Jose: the thumbnail stopped on the video's last frame, then changed again after a slight pause.
    @Test
    fun aThumbnailKeepsTheFrameItsVideoLandedOn() {
        val viewer = show()
        val player = built.single().apply {
            frame = FakeFrame
            retiresLater = true
            play()
        }
        players.land(viewer)
        assertFalse(player.isPlaying, "stops where it landed")
        viewer.onForgotten()
        player.lastFrame?.invoke(OtherFrame)
        assertSame(FakeFrame, players.still("clip"))
    }

    @Test
    fun aPressThatOutlastsTheViewerLeavesTheLandedFrameAlone() {
        val hold = players.warm(VideoSource("clip"))
        val viewer = players.lease(VideoSource("clip"), loop = true, muted = false).also { it.onRemembered() }
        val player = built.single().apply { frame = FakeFrame }
        player.play()
        players.land(viewer)
        viewer.onForgotten()
        assertFalse(player.isPlaying)
        player.frame = OtherFrame
        hold.cancel()
        assertTrue(player.released)
        assertSame(FakeFrame, players.still("clip"))
    }

    // Swapped out without a flight, there's no landing to stop it.
    @Test
    fun aHeldPlayerNobodyWatchesDoesNotPlayOn() {
        players.warm(VideoSource("clip"))
        val viewer = show()
        built.single().play()
        viewer.onForgotten()
        assertFalse(built.single().isPlaying)
    }

    @Test
    fun aVideoThatLandedWithoutAFrameTakesItsLastOne() {
        val viewer = show()
        val player = built.single().apply { retiresLater = true }
        players.land(viewer)
        viewer.onForgotten()
        player.lastFrame?.invoke(FakeFrame)
        assertSame(FakeFrame, players.still("clip"))
    }

    @Test
    fun aVideoThatTakesOffAgainPlaysOnlyIfItWasPlaying() {
        val viewer = show()
        val player = built.single().apply { frame = FakeFrame }
        players.land(viewer)
        players.takeOff(viewer)
        assertFalse(player.isPlaying, "the user had paused it")
        player.play()
        players.land(viewer)
        players.takeOff(viewer)
        assertTrue(player.isPlaying)
        // Its next last frame counts again.
        player.frame = OtherFrame
        viewer.onForgotten()
        assertSame(OtherFrame, players.still("clip"))
    }

    @Test
    fun aRowThatTookOverLeavesItsOwnLastFrame() {
        val row = show()
        val viewer = show()
        val player = built.single().apply { frame = FakeFrame }
        players.land(viewer)
        viewer.onForgotten()
        player.frame = OtherFrame
        row.onForgotten()
        assertSame(OtherFrame, players.still("clip"))
    }

    @Test
    fun onlyTheLatestFramesAreKept() {
        repeat(11) { index ->
            val row = show("clip$index")
            built.last().frame = FakeFrame
            row.onForgotten()
        }
        assertNull(players.still("clip0"))
        assertSame(FakeFrame, players.still("clip1"))
        assertSame(FakeFrame, players.still("clip10"))
    }

    // A video on show again must not lose its frame to the limit before it has drawn.
    @Test
    fun aVideoBeingReopenedKeepsItsFrame() {
        show("clip").also { built.last().frame = FakeFrame }.onForgotten()
        show("clip")
        repeat(11) { index -> show("other$index").also { built.last().frame = FakeFrame }.onForgotten() }
        assertSame(FakeFrame, players.still("clip"))
    }

    @Test
    fun hostedVideosAreLookedUpAndAlbumsAreNot() = runTest {
        val gif = Media.Hosted("https://redgifs.com/watch/cat", MediaHost.RedGifs, "cat", null, 0, 0)
        assertEquals("https://host/cat.mp4", players.sourceOf(gif)?.key)
        assertNull(players.sourceOf(Media.None))
    }

    private class FakePlayer(start: Long) : VideoPlayer() {
        var released = false
        var position = start
        var frame: ImageBitmap? = null
        var captures = 0
        var retiresLater = false
        var lastFrame: ((ImageBitmap?) -> Unit)? = null

        fun detachView() = leaveView()

        init {
            positionMs = start
        }

        override fun play() {
            isPlaying = true
        }

        override fun pause() {
            isPlaying = false
        }

        override fun updateMuted(muted: Boolean) = Unit
        override fun seekTo(positionMs: Long) = Unit
        override fun updateSpeed(speed: Float) = Unit
        override fun updateLoop(loop: Boolean) = Unit
        override fun refresh() {
            positionMs = position
        }
        @Composable
        override fun Surface(modifier: Modifier, contentScale: ContentScale, onDrawingChange: (Boolean) -> Unit) = Unit
        override fun captureFrame(): ImageBitmap? = frame.also { captures++ }
        override fun retire(onLastFrame: (ImageBitmap?) -> Unit) {
            if (retiresLater) lastFrame = onLastFrame else super.retire(onLastFrame)
        }
        override fun release() {
            released = true
        }
    }

    /** Never drawn; a real bitmap needs a graphics platform. */
    internal open class Frame : ImageBitmap {
        override val width = 1
        override val height = 1
        override val colorSpace: ColorSpace = ColorSpaces.Srgb
        override val hasAlpha = false
        override val config = ImageBitmapConfig.Argb8888

        override fun readPixels(buffer: IntArray, startX: Int, startY: Int, width: Int, height: Int, bufferOffset: Int, stride: Int) = Unit

        override fun prepareToDraw() = Unit
    }

    private object FakeFrame : Frame()
    private object OtherFrame : Frame()
}
