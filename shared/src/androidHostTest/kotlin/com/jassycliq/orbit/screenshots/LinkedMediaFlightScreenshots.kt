package com.jassycliq.orbit.screenshots

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.jassycliq.orbit.core.media.HostedVideoLookup
import com.jassycliq.orbit.core.media.LocalSharedVideoPlayers
import com.jassycliq.orbit.core.media.PlaybackMemory
import com.jassycliq.orbit.core.media.SharedVideoPlayers
import com.jassycliq.orbit.core.model.AutoplayMode
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommentTree
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.navigation.LinkedMediaKey
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.PlainPictures
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.feature.feed.FeedState
import com.jassycliq.orbit.feature.feed.FeedUi
import com.jassycliq.orbit.feature.media.MediaViewerState
import com.jassycliq.orbit.feature.media.MediaViewerUi
import com.jassycliq.orbit.feature.media.ViewerPlayback
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.jassycliq.orbit.feature.media.screen.mediaViewerScreenFor
import com.jassycliq.orbit.feature.media.screen.toLinkedViewerScreen
import com.jassycliq.orbit.feature.post.PostEvent
import com.jassycliq.orbit.feature.post.PostState
import com.jassycliq.orbit.feature.post.PostUi
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.runtime.presenter.presenterOf
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.robolectric.annotation.Config

/**
 * Media in comments: it shows without a tap, and flies to the viewer and back from its own place. Every picture is a
 * plain color, the post's own green, so frames say what is where. Pixels only, no goldens.
 */
class LinkedMediaFlightScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val pictures = PlainPictures(width = 90, height = 120) { if (it == POST_IMAGE) Color.Green else Color.Red }

    private var viewer by mutableStateOf<MediaViewerScreen?>(null)
    private var isOpen by mutableStateOf(false)
    private var appearance = AppearanceSettings()
    private val engine = SolidEngine().apply { picture = Color.Blue }
    private val players = SharedVideoPlayers(PlaybackMemory(), engine, HostedVideoLookup.None)

    private val post = Fixtures.posts[1].copy(media = Media.Image(POST_IMAGE, 1600, 1000))

    /** The report: opening a comment's image and closing it flew the post's own picture out of the feed row. */
    @Test
    @Config(qualifiers = TALL_TABLET)
    fun onlyTheCommentsImageFliesBesideTheFeed() = fliesFromItsOwnPlace(twoPane = true)

    @Test
    @Config(qualifiers = TALL_PHONE)
    fun onlyTheCommentsImageFliesOnAPhone() = fliesFromItsOwnPlace(twoPane = false)

    /** Media with no place to fly from (a link in a table, under a spoiler, blurred) moves nothing either. */
    @Test
    @Config(qualifiers = TALL_TABLET)
    fun nothingFliesForALinkThatShowsNoMedia() {
        show(twoPane = true)
        val rest = assertNotNull(frame().box(Color.Green, inPane = true))
        val check = { frame: PixelMap -> assertPostStays(rest, frame, inPane = true) }
        change(check) { open(mediaViewerScreenFor(IMAGE)) }
        change(check) { isOpen = false }
    }

    /** A video plays where it's linked, and is still the picture on its way to the viewer and home. */
    @Test
    @Config(qualifiers = TALL_TABLET)
    fun aVideoFliesAsItPlays() {
        show(twoPane = true, comments = listOf(comment("v", "![clip]($VIDEO)")))
        val home = assertNotNull(frame().box(Color.Blue, inPane = true), "The video doesn't play in its comment")
        compose.onNodeWithContentDescription("clip").performClick()
        val opening = change {}
        assertTrue(opening.all { it.box(Color.Blue, inPane = false) != null }, "The video is gone for a while as it opens")
        assertTrue(opening.any { it.isUnderWay(Color.Blue, home) }, "The video doesn't fly to the viewer")
        val closing = change { isOpen = false }
        assertTrue(closing.all { it.box(Color.Blue, inPane = false) != null }, "The video is gone for a while as it closes")
        assertTrue(closing.any { it.isUnderWay(Color.Blue, home) }, "The video doesn't fly home")
        assertTrue(home.isNear(closing.last().box(Color.Blue, inPane = true)), "The video doesn't land in its comment")
    }

    /** Autoplay off: the picture is there, and nothing plays. */
    @Test
    @Config(qualifiers = TALL_PHONE)
    fun autoplayOffShowsAStill() {
        appearance = AppearanceSettings(autoplayMedia = AutoplayMode.Never)
        show(twoPane = false, comments = listOf(comment("v", "![clip]($VIDEO)")))
        assertEquals(null, frame().box(Color.Blue, inPane = false))
        assertNotNull(frame().box(Color.Red, inPane = false))
    }

    /** Two comments link the same image; the second one's is opened. */
    private fun fliesFromItsOwnPlace(twoPane: Boolean) {
        show(twoPane)
        val before = frame()
        val rest = assertNotNull(before.box(Color.Green, twoPane))
        val both = assertNotNull(before.box(Color.Red, twoPane), "The comments' images don't show")
        val first = compose.onNodeWithContentDescription("first").fetchSemanticsNode().boundsInRoot
        val second = compose.onNodeWithContentDescription("second").fetchSemanticsNode().boundsInRoot
        assertTrue(both.isNear(Rect(first.topLeft, second.bottomRight)), "$both isn't $first to $second")

        compose.onNodeWithContentDescription("second").performClick()
        val opening = change({ assertPostStays(rest, it, twoPane) }) {}
        assertTrue(isOpen, "A tap doesn't open the image")
        val closing = change({ assertPostStays(rest, it, twoPane) }) { isOpen = false }
        listOf(opening, closing.asReversed()).forEach { flight ->
            // Near its place the flying image is a little larger than the one it came from, and around that one only.
            val near = flight.mapNotNull { it.box(Color.Red, inPane = false, except = first) }
                .filter { !it.isNear(second) && it.width < second.width * 1.4f }
            assertTrue(near.isNotEmpty(), "Nothing flies")
            assertTrue(near.all { abs(it.center.y - second.center.y) < abs(it.center.y - first.center.y) }, "Flies from the wrong image: $near")
        }
        assertTrue(second.isNear(closing.last().box(Color.Red, twoPane, except = first)))
    }

    /** The post's own picture may be dimmed or covered, but never anywhere but in its place. */
    private fun assertPostStays(rest: Rect, frame: PixelMap, inPane: Boolean) {
        val box = frame.box(Color.Green, inPane) ?: return
        assertTrue(rest.inflate(SLOP).let { it.contains(box.topLeft) && it.contains(box.bottomRight) }, "The post's picture left its place: $box, not $rest")
        if (box.width < rest.width / 4) return
        assertTrue(frame.covers(Color.Green, rest), "The post's picture is gone from a part of its place")
    }

    /** Whatever of [place] isn't [color] is under something else, not empty: checked at the corner away from the viewer's media. */
    private fun PixelMap.covers(color: Color, place: Rect): Boolean = has(color, (place.right - CORNER).toInt(), (place.top + CORNER).toInt())

    private fun PixelMap.isUnderWay(color: Color, home: Rect): Boolean =
        box(color, inPane = false)?.let { it.width > home.width * 1.1f && it.width < width * 0.9f } == true

    private fun PixelMap.has(color: Color, x: Int, y: Int): Boolean {
        val pixel = this[x, y]
        val main = maxOf(pixel.red * color.red, pixel.green * color.green, pixel.blue * color.blue)
        // The backdrop dims it.
        return main > 0.15f && pixel.red + pixel.green + pixel.blue - main < main * 0.2f
    }

    /** Where [color] is, sampled; [inPane] leaves out the feed beside it, [except] a place where it also is. */
    private fun PixelMap.box(color: Color, inPane: Boolean, except: Rect? = null): Rect? {
        var box: Rect? = null
        val hole = except?.inflate(SLOP)
        for (y in 0 until height step STEP) {
            for (x in (if (inPane) width * 3 / 10 else 0) until width step STEP) {
                if (!has(color, x, y) || hole?.contains(Offset(x.toFloat(), y.toFloat())) == true) continue
                val dot = Rect(x.toFloat(), y.toFloat(), x.toFloat(), y.toFloat())
                box = box?.let { Rect(minOf(it.left, dot.left), minOf(it.top, dot.top), maxOf(it.right, dot.right), maxOf(it.bottom, dot.bottom)) } ?: dot
            }
        }
        return box
    }

    private fun Rect.isNear(other: Rect?): Boolean =
        other != null && listOf(left - other.left, top - other.top, right - other.right, bottom - other.bottom).all { abs(it) <= SLOP }

    private fun frame(): PixelMap = compose.onRoot().captureToImage().toPixelMap()

    private fun open(screen: MediaViewerScreen?) {
        viewer = assertNotNull(screen)
        isOpen = true
    }

    /** Makes the [change] and films it. */
    private fun change(eachFrame: (PixelMap) -> Unit = {}, change: () -> Unit): List<PixelMap> {
        compose.runOnUiThread {
            change()
            Snapshot.sendApplyNotifications()
        }
        return List(FLIGHT_FRAMES) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            frame().also(eachFrame)
        }.also {
            compose.mainClock.advanceTimeBy(SETTLE_MS)
            compose.waitForIdle()
        }
    }

    private fun show(
        twoPane: Boolean,
        comments: List<CommentNode> = listOf(comment("a", "![first]($IMAGE)"), comment("b", "Not that one."), comment("c", "This one: ![second]($IMAGE)")),
    ) {
        compose.mainClock.autoAdvance = false
        val state = postState(comments)
        compose.setContent {
            OrbitSurface(dark = false, pureBlack = false) {
                CompositionLocalProvider(LocalSharedVideoPlayers provides players) {
                    Overlay(isOpen, { if (twoPane) Panes(state) else PostUi(state) }, { viewer?.let { MediaViewerUi(viewerState(it)) } })
                }
            }
        }
        repeat(2) {
            compose.mainClock.advanceTimeBy(SETTLE_MS)
            compose.waitForIdle()
        }
    }

    @Composable
    private fun Panes(state: PostState) {
        val circuit = remember {
            Circuit.Builder()
                .addPresenter<PostScreen, PostState> { _, _, _ -> presenterOf { state } }
                .addUi<PostScreen, PostState> { shown, modifier -> PostUi(shown, modifier) }
                .build()
        }
        CircuitCompositionLocals(circuit) { FeedUi(feedState()) }
    }

    private fun comment(id: String, body: String) =
        CommentNode.Comment(id, 0, "someone", body, 1, 0, false, false, VoteDirection.None, false, null, emptyList())

    /** What the presenter makes of the screen. */
    private fun viewerState(screen: MediaViewerScreen) = MediaViewerState(
        items = screen.items,
        startIndex = 0,
        hasComments = false,
        isSaving = false,
        message = null,
        sharedKey = screen.linkedFrom?.let { LinkedMediaKey(it.ownerId, it.index) },
        playback = ViewerPlayback(showControls = false),
        eventSink = {},
    )

    private fun postState(comments: List<CommentNode>) = PostState(
        post = post,
        rows = CommentTree.flatten(comments, emptySet()),
        sort = CommentSort.Confidence,
        isLoading = false,
        isRefreshing = false,
        loadingMoreIds = emptySet(),
        error = null,
        message = null,
        username = null,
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
        appearance = appearance,
        eventSink = { event -> if (event is PostEvent.OpenLinkedMedia) open(event.media.toLinkedViewerScreen(event.from)) },
    )

    private fun feedState() = FeedState(
        title = "Home",
        sort = FeedSort.Best,
        timeRange = null,
        posts = listOf(post) + Fixtures.posts.filter { it.id != post.id },
        isLoading = false,
        isRefreshing = false,
        isAppending = false,
        endReached = false,
        error = null,
        appearance = appearance.copy(postLayout = PostLayout.Compact),
        layout = PostLayout.Compact,
        feedSettings = FeedSettings(),
        readIds = emptySet(),
        hasReadPosts = false,
        subreddit = null,
        canFilterSubreddits = false,
        selectedPost = PostScreen(post.id, post.subreddit),
        canGoBack = false,
        message = null,
        posted = null,
        savedPrompt = null,
        categoryPicker = null,
        categories = emptyList(),
        categoryOf = emptyMap(),
        eventSink = {},
    )

    private companion object {
        const val POST_IMAGE = "https://i.example.com/post.png"
        const val IMAGE = "https://lemmy.world/pictrs/image/one.webp"
        const val VIDEO = "https://v.example.com/clip.mp4"
        const val SETTLE_MS = 2_000L
        const val FLIGHT_FRAMES = 40
        const val STEP = 3

        /** Sampling, rounded corners' antialiasing. */
        const val SLOP = 6f
        const val CORNER = 40f

        /** Tall, so the post's picture and its comments' are on screen together. */
        const val TALL_PHONE = "w411dp-h1500dp-normal-long-notround-any-mdpi-keyshidden-nonav"
        const val TALL_TABLET = "w1280dp-h1700dp-xlarge-long-notround-any-mdpi-keyshidden-nonav"
    }
}
