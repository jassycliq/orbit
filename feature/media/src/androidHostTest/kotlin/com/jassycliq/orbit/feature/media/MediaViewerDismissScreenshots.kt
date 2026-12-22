package com.jassycliq.orbit.feature.media

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.ExperimentalTransitionApi
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.feature.media.screen.MediaItem
import com.jassycliq.orbit.feature.media.screen.MediaViewerScreen
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.navstack.rememberSaveableNavStack
import com.slack.circuit.foundation.rememberCircuitNavigator
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.presenterOf
import com.slack.circuit.sharedelements.ProvideAnimatedTransitionScope
import com.slack.circuit.sharedelements.SharedElementTransitionLayout
import com.slack.circuit.sharedelements.SharedElementTransitionScope.AnimatedScope.Navigation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.robolectric.annotation.Config

/**
 * What a flick up on the viewer does. Settled, it opens the comments sheet. Until then it dismisses, like a flick
 * down, and once a dismiss is under way it does nothing more (a quick swipe up right after one used to open the
 * comments over the closing viewer). (Input only; no goldens.)
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalTransitionApi::class)
class MediaViewerDismissScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var navigator: Navigator
    private var dismisses = 0
    private val opened = mutableStateOf(false)

    @Test
    fun flickUpOpensComments() {
        start()
        compose.onRoot().performTouchInput { swipeUp(durationMillis = SWIPE_MS) }
        compose.waitForIdle()
        assertEquals(1, commentsShown())
    }

    @Test
    fun flickUpRightAfterDismissDoesNotOpenComments() {
        start()
        compose.onRoot().performTouchInput { swipeDown(durationMillis = SWIPE_MS) }
        compose.waitForIdle()
        assertEquals(1, dismisses)
        compose.onRoot().performTouchInput { swipeUp(durationMillis = SWIPE_MS) }
        compose.waitForIdle()
        assertEquals(1, dismisses)
        assertEquals(0, commentsShown())
    }

    @Test
    fun flickUpWhileOpeningDismisses() = flickUpWhileOpening()

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun flickUpWhileOpeningDismissesFoldable() = flickUpWhileOpening()

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun flickUpWhileOpeningDismissesTablet() = flickUpWhileOpening()

    private fun flickUpWhileOpening() {
        startOpening()
        compose.onRoot().performTouchInput { swipeUp(durationMillis = SWIPE_MS) }
        compose.waitForIdle()
        assertEquals(1, dismisses)
        assertEquals(0, commentsShown())
    }

    /** The drag that started while the viewer was opening still dismisses if the viewer settles under the finger. */
    @Test
    fun flickUpKeepsItsMeaningWhenViewerSettlesUnderFinger() {
        startOpening()
        compose.onRoot().performTouchInput {
            down(center)
            moveBy(Offset(0f, -height * 0.15f), delayMillis = STEP_MS)
        }
        compose.runOnIdle { opened.value = true }
        compose.waitForIdle()
        compose.onRoot().performTouchInput {
            moveBy(Offset(0f, -height * 0.15f), delayMillis = STEP_MS)
            up()
        }
        compose.waitForIdle()
        assertEquals(1, dismisses)
        assertEquals(0, commentsShown())
    }

    /** Once that opening has finished, a flick up opens the comments. */
    @Test
    fun flickUpOpensCommentsOnceOpened() {
        startOpening()
        compose.runOnIdle { opened.value = true }
        compose.waitForIdle()
        compose.onRoot().performTouchInput { swipeUp(durationMillis = SWIPE_MS) }
        compose.waitForIdle()
        assertEquals(0, dismisses)
        assertEquals(1, commentsShown())
    }

    private fun commentsShown() = compose.onAllNodesWithText(COMMENTS, useUnmergedTree = true).fetchSemanticsNodes().size

    /** The viewer held half way into its opening transition until [opened]. */
    private fun startOpening() {
        compose.setContent {
            OrbitSurface(dark = true, pureBlack = false) {
                CircuitCompositionLocals(circuit) {
                    SharedElementTransitionLayout {
                        val state = remember { SeekableTransitionState(false) }
                        LaunchedEffect(opened.value) { if (opened.value) state.snapTo(true) else state.seekTo(0.5f, true) }
                        rememberTransition(state).AnimatedContent(
                            modifier = Modifier.fillMaxSize(),
                            // Like the real overlay: it fades, and fills the window from the first frame.
                            transitionSpec = { (fadeIn() togetherWith fadeOut()).using(null) },
                            content = { shown -> if (shown) ProvideAnimatedTransitionScope(Navigation, this, content = { MediaViewerUi(viewerState()) }) },
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private val circuit: Circuit
        get() = Circuit.Builder()
            .addPresenter<PostScreen, Post> { screen, _, _ -> presenterOf(body = { Post(screen.postId) }) }
            .addUi<PostScreen, Post>(
                content = { state, modifier ->
                    Box(modifier.fillMaxSize(), content = { Text(if (state.id == POST_ID) COMMENTS else ROOT) })
                },
            )
            .addPresenter<MediaViewerScreen, MediaViewerState> { _, _, _ -> presenterOf(body = { viewerState() }) }
            .addUi<MediaViewerScreen, MediaViewerState>(content = { state, modifier -> MediaViewerUi(state, modifier) })
            .build()

    private fun start() {
        compose.setContent {
            OrbitSurface(dark = true, pureBlack = false) {
                CircuitCompositionLocals(circuit) {
                    SharedElementTransitionLayout {
                        val stack = rememberSaveableNavStack(PostScreen("root"))
                        navigator = rememberCircuitNavigator(stack, onRootPop = {})
                        NavigableCircuitContent(navigator = navigator, navStack = stack)
                    }
                }
            }
        }
        compose.runOnIdle { navigator.goTo(MediaViewerScreen(listOf(ITEM), postId = POST_ID, fromPostMedia = true)) }
        compose.waitForIdle()
        // Paused, the clock would hold the touch events back.
        compose.mainClock.autoAdvance = true
    }

    /**
     * Dismiss is only counted, not popped: the viewer stays on screen as it does for the length of its real exit
     * (the flight back into the thumbnail), so the second swipe always lands on a closing viewer.
     */
    private fun viewerState() = MediaViewerState(
        items = listOf(ITEM),
        startIndex = 0,
        hasComments = true,
        isSaving = false,
        message = null,
        sharedPostId = POST_ID,
        playback = ViewerPlayback(showControls = false),
        commentsPostId = POST_ID,
        eventSink = { if (it == MediaViewerEvent.Dismiss) dismisses++ },
    )

    private data class Post(val id: String) : CircuitUiState

    private companion object {
        const val POST_ID = "p1"
        const val COMMENTS = "comments" // not-ui-text: test marker
        const val ROOT = "root" // not-ui-text: test marker
        const val SWIPE_MS = 60L
        const val STEP_MS = 20L
        val ITEM = MediaItem("https://i.redd.it/one.png", isVideo = false, width = 1600, height = 900)
    }
}
