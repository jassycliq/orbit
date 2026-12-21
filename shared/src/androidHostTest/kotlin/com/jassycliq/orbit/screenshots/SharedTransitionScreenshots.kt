package com.jassycliq.orbit.screenshots

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommentTree
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Media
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
import com.jassycliq.orbit.feature.media.MediaViewerState
import com.jassycliq.orbit.feature.media.ViewerPlayback
import com.jassycliq.orbit.feature.media.MediaViewerUi
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.post.PostState
import com.jassycliq.orbit.feature.post.PostUi
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.runtime.presenter.presenterOf
import com.slack.circuit.sharedelements.ProvideAnimatedTransitionScope
import com.slack.circuit.sharedelements.ProvideStaticAnimatedTransitionScope
import com.slack.circuit.sharedelements.SharedElementTransitionLayout
import com.slack.circuit.sharedelements.SharedElementTransitionScope.AnimatedScope.Navigation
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

    private val mediaPost = Fixtures.posts[1].copy(media = Media.Image("https://i.redd.it/m3e.png", 1600, 900, previewUrl = "https://preview.redd.it/m3e.png"))

    private fun feed(selected: PostScreen? = null) = FeedState(
        title = "Home",
        sort = FeedSort.Best,
        timeRange = null,
        posts = listOf(mediaPost) + Fixtures.posts.filter { it.id != mediaPost.id },
        isLoading = false,
        isRefreshing = false,
        isAppending = false,
        endReached = false,
        error = null,
        appearance = AppearanceSettings(postLayout = PostLayout.Large),
        layout = PostLayout.Large,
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
        eventSink = {},
    )

    private val post = PostState(
        post = mediaPost,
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
        sharedPostId = mediaPost.id,
        playback = ViewerPlayback(),
        eventSink = {},
    )

    /** Feed row → post page: the media and the title fly into the post header. */
    @Test
    fun feedToPost() = midFlight("transition_feed_to_post") { pushed -> Push(pushed, { FeedUi(feed()) }) { PostUi(post) } }

    /** Feed thumbnail → media viewer: the image flies out of the row while the backdrop fades in. */
    @Test
    fun feedToViewer() = midFlight("transition_feed_to_viewer") { pushed -> Push(pushed, { FeedUi(feed()) }) { MediaViewerUi(viewer) } }

    /** Two-pane: picking a post flies its media from the row (which stays put) into the detail pane. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tabletSelectPost() = midFlight("transition_tablet_select_post") { picked ->
        CircuitCompositionLocals(postCircuit()) {
            SharedElementTransitionLayout {
                // The Home screen sits still underneath, as when nothing is being pushed.
                ProvideStaticAnimatedTransitionScope(Navigation) {
                    FeedUi(feed(selected = if (picked) PostScreen(mediaPost.id, mediaPost.subreddit) else null))
                }
            }
        }
    }

    private fun postCircuit() = Circuit.Builder()
        .addPresenter<PostScreen, PostState> { _, _, _ -> presenterOf { post } }
        .addUi<PostScreen, PostState> { state, modifier -> PostUi(state, modifier) }
        .build()

    /** A screen push the way Circuit's animated decorator does it: each side gets the Navigation scope. */
    @Composable
    private fun Push(pushed: Boolean, from: @Composable () -> Unit, to: @Composable () -> Unit) {
        SharedElementTransitionLayout {
            AnimatedContent(pushed, transitionSpec = { fadeIn() togetherWith fadeOut() }) { top ->
                ProvideAnimatedTransitionScope(Navigation, this) { if (top) to() else from() }
            }
        }
    }

    private fun midFlight(name: String, content: @Composable (Boolean) -> Unit) {
        val flipped: MutableState<Boolean> = mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            OrbitSurface(dark = false, pureBlack = false) { content(flipped.value) }
        }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.runOnUiThread {
            flipped.value = true
            Snapshot.sendApplyNotifications()
        }
        // One frame to compose the new side and start the transition, then part of the flight.
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(MID_FLIGHT_MS)
        compose.onRoot().captureRoboImage(goldenPath(name))
    }

    private companion object {
        const val SETTLE_MS = 2_000L
        const val MID_FLIGHT_MS = 64L
    }
}
