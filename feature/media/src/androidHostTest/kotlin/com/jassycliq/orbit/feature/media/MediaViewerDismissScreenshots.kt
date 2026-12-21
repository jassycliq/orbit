package com.jassycliq.orbit.feature.media

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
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
import com.slack.circuit.sharedelements.SharedElementTransitionLayout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Jose's report: swiping media away and then quickly swiping up opened the comments sheet over the closing
 * viewer. The viewer keeps taking input, but the comments sheet only opens once it has settled and isn't
 * dismissing. (Input only; no goldens.)
 */
@OptIn(ExperimentalSharedTransitionApi::class)
class MediaViewerDismissScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var navigator: Navigator
    private var dismisses = 0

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

    private fun commentsShown() = compose.onAllNodesWithText(COMMENTS, useUnmergedTree = true).fetchSemanticsNodes().size

    private fun start() {
        val circuit = Circuit.Builder()
            .addPresenter<PostScreen, Post> { screen, _, _ -> presenterOf(body = { Post(screen.postId) }) }
            .addUi<PostScreen, Post>(
                content = { state, modifier ->
                    Box(modifier.fillMaxSize(), content = { Text(if (state.id == POST_ID) COMMENTS else ROOT) })
                },
            )
            .addPresenter<MediaViewerScreen, MediaViewerState> { _, _, _ -> presenterOf(body = { viewerState() }) }
            .addUi<MediaViewerScreen, MediaViewerState>(content = { state, modifier -> MediaViewerUi(state, modifier) })
            .build()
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
        val ITEM = MediaItem("https://i.redd.it/one.png", isVideo = false, width = 1600, height = 900)
    }
}
