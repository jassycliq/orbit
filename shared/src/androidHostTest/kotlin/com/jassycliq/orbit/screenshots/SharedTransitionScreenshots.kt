package com.jassycliq.orbit.screenshots

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import com.jassycliq.orbit.core.navigation.PostMediaKey
import com.jassycliq.orbit.core.media.SharedVideoPlayers
import com.jassycliq.orbit.core.media.PlaybackMemory
import com.jassycliq.orbit.core.media.LocalSharedVideoPlayers
import com.jassycliq.orbit.core.media.HostedVideoLookup
import com.jassycliq.orbit.feature.feed.FeedEvent
import com.jassycliq.orbit.core.navigation.ProvideNavigationBackDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.BackEventCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.IntOffset
import com.dropbox.differ.SimpleImageComparator
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommentTree
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.designsystem.components.OrbitSharedElementLayout
import com.jassycliq.orbit.core.designsystem.components.OverlayUnderlay
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.goldenPath
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.feature.feed.FeedState
import com.jassycliq.orbit.feature.feed.FeedUi
import com.jassycliq.orbit.feature.media.MediaViewerEvent
import com.jassycliq.orbit.feature.media.MediaViewerState
import com.jassycliq.orbit.feature.media.ViewerPlayback
import com.jassycliq.orbit.feature.media.MediaViewerUi
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.media.screen.toViewerItems
import com.jassycliq.orbit.feature.post.PostState
import com.jassycliq.orbit.feature.post.PostUi
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.runtime.presenter.presenterOf
import com.slack.circuit.sharedelements.ProvideAnimatedTransitionScope
import com.slack.circuit.sharedelements.ProvideStaticAnimatedTransitionScope
import com.slack.circuit.sharedelements.SharedElementTransitionScope.AnimatedScope.Navigation
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.robolectric.annotation.Config

/**
 * Shared element flights frozen mid-way (design/MOTION_AUDIT.md M44). They cross features (feed, post, media
 * viewer), so they live in :shared, the one module that may see every feature implementation. Each test settles the "from" side,
 * flips to the "to" side, runs the clock part of the way and captures, so a flight that stops matching
 * (a key typo, a missing scope) shows up as a plain crossfade in the diff. Images don't load in tests, so
 * the media is the tonal placeholder box.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
class SharedTransitionScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    private val linkPost = Fixtures.posts[2].copy(media = Media.Link("https://github.com/jassycliq/orbit", previewUrl = null))
    private val mediaPost = Fixtures.posts[1].copy(media = Media.Image("https://i.redd.it/m3e.png", 1600, 900, previewUrl = "https://preview.redd.it/m3e.png"))

    private val videoPost = mediaPost.copy(media = Media.Video("https://v.example.com/clip.mp4", hlsUrl = null, 1600, 900, posterUrl = null, isGif = false))

    private fun feed(selected: PostScreen? = null, layout: PostLayout = PostLayout.Large) = FeedState(
        title = "Home",
        sort = FeedSort.Best,
        timeRange = null,
        posts = listOf(firstPost, linkPost) + Fixtures.posts.filter { it.id != mediaPost.id && it.id != linkPost.id },
        isLoading = false,
        isRefreshing = false,
        isAppending = false,
        endReached = false,
        error = null,
        appearance = AppearanceSettings(postLayout = layout),
        layout = layout,
        feedSettings = FeedSettings(),
        readIds = emptySet(),
        hasReadPosts = false,
        subreddit = null,
        canFilterSubreddits = false,
        selectedPost = selected,
        canGoBack = false,
        message = null,
        posted = null,
        savedPrompt = null,
        categoryPicker = null,
        categories = emptyList(),
        categoryOf = emptyMap(),
        eventSink = { if (it is FeedEvent.ClosePostPane) onClosePane() },
    )

    /** The post on top of the feed. */
    private var firstPost = mediaPost

    private var onClosePane: () -> Unit = {}

    private fun post(post: Post = mediaPost) = PostState(
        post = post,
        rows = CommentTree.flatten(Fixtures.comments, emptySet()),
        sort = CommentSort.Confidence,
        isLoading = false,
        isRefreshing = false,
        loadingMoreIds = emptySet(),
        error = null,
        message = null,
        username = "compose_fan",
        externalUrl = null,
        isContextView = false,
        hasMoreParents = false,
        isLoadingParents = false,
        focusedIndex = null,
        allCollapsed = false,
        newCount = 0,
        commentSettings = CommentSettings(),
        savedPrompt = null,
        categoryPicker = null,
        categories = emptyList(),
        categoryOf = emptyMap(),
        appearance = AppearanceSettings(),
        eventSink = {},
    )

    private val viewer = MediaViewerState(
        items = listOf(MediaItem("https://i.redd.it/m3e.png", isVideo = false, width = 1600, height = 900, posterUrl = "https://preview.redd.it/m3e.png")),
        startIndex = 0,
        hasComments = true,
        isSaving = false,
        message = null,
        sharedKey = PostMediaKey(mediaPost.id),
        playback = ViewerPlayback(),
        eventSink = {},
    )

    /** Feed row → post page on a phone: a plain screen transition. Nothing flies, media included. */
    @Test
    fun feedToPost() = midFlight("transition_feed_to_post") { pushed -> Push(pushed, { FeedUi(feed()) }, { PostUi(post()) }) }

    /** Feed thumbnail → media viewer, on a phone too: the image flies out of the row while the backdrop fades in. */
    @Test
    fun feedToViewer() = midFlight("transition_feed_to_viewer") { open -> Overlay(open, { FeedUi(feed()) }, { MediaViewerUi(viewer) }) }

    /** Two-pane: the picked row grows into the detail pane as one card, its parts rearranging on it; the row stays put. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tabletSelectPost() = midFlight("transition_tablet_select_post") { picked -> TwoPane(mediaPost.takeIf { picked }) }

    /** A post that plays its video as it opens: the video is in the picture on its way there, not also waiting where it lands. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tabletSelectVideoPost() {
        firstPost = videoPost
        val players = SharedVideoPlayers(PlaybackMemory(), SolidEngine(), HostedVideoLookup.None)
        midFlight("transition_tablet_select_video_post") { picked ->
            CompositionLocalProvider(
                LocalSharedVideoPlayers provides players,
                content = { TwoPane(videoPost.takeIf { picked }, PostLayout.Compact) },
            )
        }
        // On to its place in the pane, where the video's own view takes over from the picture without a gap.
        val fades = List(LANDING_FRAMES) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            val frame = compose.onRoot().captureToImage().toPixelMap()
            (0 until frame.height step 8).maxOf { y -> frame[frame.width * 3 / 8, y].let { it.red - it.green } }
        }
        assertTrue(fades.zipWithNext().all { (before, after) -> after >= before - 0.01f }, "The video blinks: $fades")
        assertTrue(fades.last() > 0.99f, "The video never lands: $fades")
    }

    /** The same from compact rows. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tabletSelectCompactPost() =
        midFlight("transition_tablet_select_compact_post") { picked -> TwoPane(mediaPost.takeIf { picked }, PostLayout.Compact) }

    /** Picking another post while one is open: the open one shrinks toward its row and fades as the new one grows out of its own. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tabletSwitchPosts() = midFlight("transition_tablet_switch_posts") { switched -> TwoPane(if (switched) linkPost else mediaPost) }

    /** The first frame of leaving: the open post's picture still has its round corners. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tabletLeavingKeepsCorners() {
        val open = mutableStateOf<Post?>(null)
        fly(afterMs = 0, first = { open.value = mediaPost }) { closed -> TwoPane(open.value.takeUnless { closed }) }
        // Asserted instead of a golden: a first frame's text antialiasing differs between runs.
        val frame = compose.onRoot().captureToImage().toPixelMap()
        val x = frame.width * 2 / 3
        val y = frame.height / 2
        val picture = frame[x, y]
        val left = (x downTo 0).first { frame[it, y] != picture } + 1
        val top = (y downTo 0).first { frame[x, it] != picture } + 1
        assertNotEquals(picture, frame[left + 2, top + 2], "The picture's corner is square")
    }

    /** A slow drag on the viewer is the start of the flight home: the media shrinks toward its thumbnail under the finger. */
    @Test
    fun viewerDrag() = dragViewer("transition_viewer_drag", from = { FeedUi(feed()) })

    @Test
    @Config(qualifiers = WIDE_FOLDABLE)
    fun viewerDragFoldable() = dragViewer("transition_viewer_drag_foldable", from = { FeedPanes(null, PostLayout.Compact) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun viewerDragTablet() = dragViewer("transition_viewer_drag_tablet", from = { FeedPanes(null, PostLayout.Compact) })

    /** With the post open, the media goes home to the picture in the pane. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun viewerDragOverPost() = dragViewer("transition_viewer_drag_over_post", from = { FeedPanes(mediaPost, PostLayout.Compact) })

    /** Drags the open viewer slowly down (held: [name]), then lets go: the flight goes on from there ([name]_released). */
    private fun dragViewer(name: String, from: @Composable () -> Unit) {
        lateinit var view: View
        val closed = mutableStateOf(false)
        val state = viewer.copy(eventSink = { if (it == MediaViewerEvent.Dismiss) closed.value = true })
        fly(afterMs = SETTLE_MS) { open ->
            view = LocalView.current
            Overlay(open && !closed.value, from, { MediaViewerUi(state) })
        }
        compose.waitForIdle()
        val start = SystemClock.uptimeMillis()
        fun touch(action: Int, step: Int) {
            compose.runOnUiThread {
                val y = view.height * (0.4f + DRAG_DISTANCE * step / DRAG_STEPS)
                val event = MotionEvent.obtain(start, start + step * FRAME_MS, action, view.width / 2f, y, 0)
                view.dispatchTouchEvent(event)
                event.recycle()
                Snapshot.sendApplyNotifications()
            }
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
        }
        touch(MotionEvent.ACTION_DOWN, 0)
        (1..DRAG_STEPS).forEach { touch(MotionEvent.ACTION_MOVE, it) }
        compose.onRoot().captureRoboImage(goldenPath(name))
        touch(MotionEvent.ACTION_UP, DRAG_STEPS)
        assertTrue(closed.value, "The drag didn't close the viewer")
        compose.mainClock.advanceTimeBy(MID_FLIGHT_MS)
        compose.onRoot().captureRoboImage(goldenPath("${name}_released"))
    }

    /** Closing with a long back gesture: the post flies home as one card from where the finger left it, still shrunk. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tabletBackGesture() = closeByGesture("transition_tablet_back_gesture", progress = 0.8f)

    /** A quick flick back, let go before the post shrank much, is the same flight. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tabletBackFlick() = closeByGesture("transition_tablet_back_flick", progress = 0.05f)

    private fun closeByGesture(name: String, progress: Float) {
        lateinit var back: OnBackPressedDispatcher
        val open = mutableStateOf<Post?>(null)
        onClosePane = { open.value = null }
        fly(afterMs = SETTLE_MS, first = { open.value = mediaPost }) {
            back = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            ProvideNavigationBackDispatcher { TwoPane(open.value) }
        }
        compose.runOnUiThread {
            back.dispatchOnBackStarted(BackEventCompat(1f, 400f, 0f, BackEventCompat.EDGE_LEFT))
            listOf(progress / 2, progress).forEach { back.dispatchOnBackProgressed(BackEventCompat(1f + it * 200f, 400f, it, BackEventCompat.EDGE_LEFT)) }
            Snapshot.sendApplyNotifications()
        }
        // The post has shrunk under the finger by the time it lets go.
        repeat(4) {
            compose.waitForIdle()
            compose.mainClock.advanceTimeByFrame()
        }
        compose.waitForIdle()
        compose.runOnUiThread {
            back.onBackPressed()
            Snapshot.sendApplyNotifications()
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(MID_FLIGHT_MS)
        compose.onRoot().captureRoboImage(goldenPath(name), roborazziOptions = softEdges)
    }

    /** A post's page pushed over a pane with that same post slides in and back out whole: it never mixes with the pane's copy. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tabletPageOverSamePost() = slideOverPane("transition_tablet_page_over_same_post", mediaPost)

    @Test
    @Config(qualifiers = WIDE_FOLDABLE)
    fun foldablePageOverSamePost() = slideOverPane("transition_foldable_page_over_same_post", linkPost)

    /** A GIF, as a video's controls do leave the page: they go to the pane with the one player. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tabletVideoPageOverSamePost() =
        slideOverPane("transition_tablet_video_page_over_same_post", videoPost.copy(media = (videoPost.media as Media.Video).copy(isGif = true)))

    private fun slideOverPane(name: String, post: Post) {
        if (post != linkPost) firstPost = post
        val players = SharedVideoPlayers(PlaybackMemory(), SolidEngine(), HostedVideoLookup.None)
        val pushed = mutableStateOf(false)
        val state = post(post).let { it.copy(appearance = it.appearance.copy(showMediaProgress = false)) }
        var left = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            OrbitSurface(dark = false, pureBlack = false) {
                CompositionLocalProvider(LocalSharedVideoPlayers provides players) {
                    Push(
                        pushed.value,
                        from = { FeedPanes(post, PostLayout.Compact) },
                        to = { Box(Modifier.onGloballyPositioned { left = it.positionInRoot().x.roundToInt() }, content = { PostUi(state) }) },
                        motion = { pageSlide() },
                    )
                }
            }
        }
        fun slide(open: Boolean, forMs: Long): PixelMap {
            compose.runOnUiThread {
                pushed.value = open
                Snapshot.sendApplyNotifications()
            }
            compose.waitForIdle()
            compose.mainClock.advanceTimeByFrame()
            compose.mainClock.advanceTimeBy(forMs)
            compose.waitForIdle()
            return compose.onRoot().captureToImage().toPixelMap()
        }
        slide(open = false, SETTLE_MS)
        val opening = slide(open = true, SLIDE_MS / 2L)
        val openingLeft = left
        compose.onRoot().captureRoboImage(goldenPath(name))
        val page = slide(open = true, SETTLE_MS)
        assertEquals(0, left)
        val closing = slide(open = false, SLIDE_MS / 2L)
        assertEquals(0, opening.differences(page, openingLeft), "The page changed on its way in")
        assertEquals(0, closing.differences(page, left), "The page changed on its way out")
    }

    /** How many sampled pixels of [page] look different here, where it has slid to [left]; the smoothing of round corners isn't. */
    private fun PixelMap.differences(page: PixelMap, left: Int): Int {
        assertTrue(left in 1 until width, "The page isn't half way: $left")
        return (0 until height step 3).sumOf { y -> (left until width step 3).count { x -> !this[x, y].isCloseTo(page[x - left, y]) } }
    }

    private fun Color.isCloseTo(other: Color): Boolean =
        maxOf(abs(red - other.red), abs(green - other.green), abs(blue - other.blue)) < 0.3f

    /** Two-pane, no post open: a row's thumbnail flies into the viewer, as on a phone. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tabletRowToViewer() = midFlight("transition_tablet_row_to_viewer") { open -> Overlay(open, { FeedPanes(null) }, { MediaViewerUi(viewer) }) }

    /** Two-pane, the post open: its picture in the pane is the one that flies. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tabletPostToViewer() = midFlight("transition_tablet_post_to_viewer") { open -> Overlay(open, { FeedPanes(mediaPost) }, { MediaViewerUi(viewer) }) }

    /** The viewer opened from the pane is the pane's business: the row's thumbnail of the same post never changes, there or back. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun rowIgnoresVideoOpenedFromPane() = viewerOverPane(tallVideo(isGif = false), PostLayout.Compact)

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun rowIgnoresGifOpenedFromPane() = viewerOverPane(tallVideo(isGif = true), PostLayout.Compact)

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun rowIgnoresImageOpenedFromPane() = viewerOverPane(mediaPost, PostLayout.Compact)

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun largeRowIgnoresVideoOpenedFromPane() = viewerOverPane(tallVideo(isGif = false), PostLayout.Large)

    /** Opened from the thumbnail itself, the video does come home to it and stays there. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun rowTakesVideoOpenedFromIt() {
        val stage = ViewerStage(tallVideo(isGif = false), PostLayout.Compact)
        stage.playOn()
        assertEquals(0, stage.rowFrame().playedPixels(), "The row shows the video before it was opened")
        stage.show(viewer = true)
        stage.show(viewer = false)
        assertTrue(stage.rowFrame().playedPixels() > 0, "The video didn't land in its row")
    }

    /** The post is closed, or another picked, before its media has landed in the pane: the media ends in the air. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun paneClosesWhileMediaLands() = leavePaneWhileMediaLands(next = null)

    @Test
    @Config(qualifiers = WIDE_FOLDABLE)
    fun paneClosesWhileMediaLandsOnFoldable() = leavePaneWhileMediaLands(next = null)

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun paneSwitchesWhileMediaLands() = leavePaneWhileMediaLands(next = linkPost)

    private fun leavePaneWhileMediaLands(next: Post?) {
        val stage = ViewerStage(tallVideo(isGif = false), PostLayout.Compact)
        stage.pick()
        stage.show(viewer = true)
        for (wait in listOf(4, 12, 25)) {
            stage.start { stage.open.value = false }
            stage.frames(wait)
            val before = stage.playedInPane()
            stage.start { stage.picked.value = next }
            // Each frame waits for layout to be done, which it never was while two places claimed the media.
            val film = List(FLIGHT_FRAMES) {
                stage.frames(1)
                stage.playedInPane()
            }
            assertTrue(film.first() > before / 2, "$wait frames in, it's gone at once: $before, then $film")
            assertTrue(film.last() < before / 20, "$wait frames in, it stays: $before, then $film")
            stage.pick()
            stage.show(viewer = true)
        }
    }

    private fun viewerOverPane(post: Post, layout: PostLayout) {
        val stage = ViewerStage(post, layout)
        stage.pick()
        val before = stage.rowFrame()
        val check = { frame: List<Color> -> assertEquals(0, frame.playedPixels(), "The row's thumbnail joined the viewer's flight") }
        check(before)
        stage.show(viewer = true, eachFrame = check)
        stage.show(viewer = false, eachFrame = check)
        assertEquals(before, stage.rowFrame(), "The row changed after the viewer closed")
    }

    private fun tallVideo(isGif: Boolean) =
        mediaPost.copy(media = Media.Video("https://v.example.com/tall.mp4", hlsUrl = null, 900, 1600, posterUrl = null, isGif = isGif))

    /** The feed beside its pane with the viewer over both, driven frame by frame. Tall media stays clear of the list while it flies. */
    private inner class ViewerStage(private val post: Post, private val layout: PostLayout) {
        val picked = mutableStateOf<Post?>(null)
        val open = mutableStateOf(false)
        private val engine = SolidEngine()
        private val players = SharedVideoPlayers(PlaybackMemory(), engine, HostedVideoLookup.None)
        private val state = viewer.copy(items = checkNotNull(post.media.toViewerItems()))

        init {
            firstPost = post
            compose.mainClock.autoAdvance = false
            compose.setContent {
                OrbitSurface(dark = false, pureBlack = false) {
                    CompositionLocalProvider(LocalSharedVideoPlayers provides players) {
                        Overlay(open.value, { FeedPanes(picked.value, layout) }, { MediaViewerUi(state) })
                    }
                }
            }
            compose.mainClock.advanceTimeBy(SETTLE_MS)
        }

        /** Opens the post in the pane, where its video plays on. */
        fun pick() {
            change { picked.value = post }
            playOn()
        }

        /** From here on the video's picture is one no row has shown ([PLAYED]). */
        fun playOn() = change { engine.picture = PLAYED }

        fun show(viewer: Boolean, eachFrame: (List<Color>) -> Unit = {}) = change(eachFrame) { open.value = viewer }

        private fun change(eachFrame: (List<Color>) -> Unit = {}, change: () -> Unit) {
            start(change)
            repeat(FLIGHT_FRAMES) {
                frames(1)
                eachFrame(rowFrame())
            }
            compose.mainClock.advanceTimeBy(SETTLE_MS)
            compose.waitForIdle()
        }

        /** Makes a [change] and leaves the clock to the test. */
        fun start(change: () -> Unit) = compose.runOnUiThread {
            change()
            Snapshot.sendApplyNotifications()
        }

        fun frames(count: Int) = repeat(count) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
        }

        /** How much of the video ([PLAYED]) shows beside the list, sampled. */
        fun playedInPane(): Int {
            val frame = compose.onRoot().captureToImage().toPixelMap()
            return (0 until frame.height step 6).sumOf { y ->
                (frame.width * 4 / 10 until frame.width step 6).count { x -> frame[x, y].let { it.blue - it.red > 0.1f && it.blue - it.green > 0.1f } }
            }
        }

        /** The list's side of the window, sampled. */
        fun rowFrame(): List<Color> {
            val frame = compose.onRoot().captureToImage().toPixelMap()
            return (0 until frame.height step 6).flatMap { y -> (0 until frame.width * 3 / 10 step 6).map { x -> frame[x, y] } }
        }
    }

    /** Pixels of [PLAYED], also as the viewer's backdrop dims it. */
    private fun List<Color>.playedPixels(): Int = count { it.blue > 0.2f && it.red < 0.02f && it.green < 0.02f }

    /** While its post is open, a row shows what it did before: each part that flew out has a stand-in. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tabletRowStaysWhole() = midFlight("transition_tablet_row_stays_whole", SETTLE_MS) { picked -> TwoPane(mediaPost.takeIf { picked }) }

    @Composable
    private fun TwoPane(open: Post?, layout: PostLayout = PostLayout.Large) {
        OrbitSharedElementLayout {
            // The Home screen sits still underneath, as when nothing is being pushed.
            ProvideStaticAnimatedTransitionScope(Navigation, content = { FeedPanes(open, layout) })
        }
    }

    @Composable
    private fun FeedPanes(open: Post?, layout: PostLayout = PostLayout.Large) {
        val circuit = remember { postCircuit() }
        CircuitCompositionLocals(circuit) { FeedUi(feed(selected = open?.let { PostScreen(it.id, it.subreddit) }, layout = layout)) }
    }

    private fun postCircuit() = Circuit.Builder()
        .addPresenter<PostScreen, PostState> { screen, _, _ -> presenterOf { post(if (screen.postId == linkPost.id) linkPost else firstPost) } }
        .addUi<PostScreen, PostState> { state, modifier -> PostUi(state, modifier) }
        .build()

    /** A screen push as the app does it: under a media overlay that isn't up, each side with the Navigation scope. */
    @Composable
    private fun Push(
        pushed: Boolean,
        from: @Composable () -> Unit,
        to: @Composable () -> Unit,
        motion: AnimatedContentTransitionScope<Boolean>.() -> ContentTransform = { fadeIn() togetherWith fadeOut() },
    ) {
        OrbitSharedElementLayout {
            OverlayUnderlay(updateTransition(EnterExitState.Visible)) {
                AnimatedContent(pushed, transitionSpec = motion) { top ->
                    ProvideAnimatedTransitionScope(Navigation, this) { if (top) to() else from() }
                }
            }
        }
    }

    /** The page slides over what it covers, as in a tab's stack. */
    private fun AnimatedContentTransitionScope<Boolean>.pageSlide(): ContentTransform {
        val spec = tween<IntOffset>(SLIDE_MS, easing = LinearEasing)
        return if (targetState) {
            slideInHorizontally(spec) { it } togetherWith slideOutHorizontally(spec) { -it / 4 }
        } else {
            (slideInHorizontally(spec) { -it / 4 } togetherWith slideOutHorizontally(spec) { it }).apply { targetContentZIndex = -1f }
        }
    }

    private fun midFlight(name: String, afterMs: Long = MID_FLIGHT_MS, content: @Composable (Boolean) -> Unit) {
        fly(afterMs, content = content)
        compose.onRoot().captureRoboImage(goldenPath(name))
    }

    private fun fly(afterMs: Long, first: () -> Unit = {}, content: @Composable (Boolean) -> Unit) {
        val flipped: MutableState<Boolean> = mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            OrbitSurface(dark = false, pureBlack = false) { content(flipped.value) }
        }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        // What the user did before the change under test, all the way to its end.
        compose.runOnUiThread {
            first()
            Snapshot.sendApplyNotifications()
        }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.runOnUiThread {
            flipped.value = true
            Snapshot.sendApplyNotifications()
        }
        // One frame to compose the new side and start the transition, then part of the flight.
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(afterMs)
    }

    private companion object {
        /** The rounding of a shrunk card is off by a fraction of a pixel from run to run, a shade in its corners. */
        val softEdges = RoborazziOptions(
            compareOptions = RoborazziOptions.CompareOptions(imageComparator = SimpleImageComparator(maxDistance = 0.05f), changeThreshold = 0f),
        )
        const val SETTLE_MS = 2_000L
        const val MID_FLIGHT_MS = 64L
        const val SLIDE_MS = 320
        const val LANDING_FRAMES = 60
        const val FRAME_MS = 16L
        const val FLIGHT_FRAMES = 45
        val PLAYED = Color.Blue
        const val DRAG_STEPS = 40

        /** Of the window's height. */
        const val DRAG_DISTANCE = 0.3f

        /** A large foldable's inner screen in landscape, wide enough for two panes. */
        const val WIDE_FOLDABLE = "w932dp-h704dp-large-notlong-notround-any-420dpi-keyshidden-nonav"
    }
}
