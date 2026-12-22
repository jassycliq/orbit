package com.jassycliq.orbit.feature.home

import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.jassycliq.orbit.core.designsystem.components.OrbitListDetail
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.keyboard.KeyCommand
import com.jassycliq.orbit.core.keyboard.KeyCommandDispatcher
import com.jassycliq.orbit.core.keyboard.LocalKeyCommands
import com.jassycliq.orbit.core.navigation.OrbitBackHandler
import com.jassycliq.orbit.core.navigation.ProvideNavigationBackDispatcher
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.goldenPath
import com.jassycliq.orbit.feature.communities.screen.CommunitiesScreen
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.rememberCircuitNavigator
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.presenterOf
import com.slack.circuit.sharedelements.SharedElementTransitionLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.robolectric.annotation.Config

/**
 * Back on a list-detail screen in the Posts tab's real stack: a detail open beside the list closes before back goes
 * to the stack or leaves the tab.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
class TwoPaneBackScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var navigator: Navigator
    private lateinit var backDispatcher: OnBackPressedDispatcher
    private val keys = KeyCommandDispatcher()

    /** Each feed's open post, by feed. */
    private val open = mutableMapOf<String, (String?) -> Unit>()

    /** "Find in Comments" is open inside the detail. */
    private val finding = mutableStateOf(false)
    private var leftTab = 0

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun closesTheDetailThenLeavesOnTablet() = closesTheDetailThenLeaves()

    @Test
    @Config(qualifiers = WIDE_FOLDABLE)
    fun closesTheDetailThenLeavesOnWideFoldable() = closesTheDetailThenLeaves()

    /** One pane: a post picked while the window was wide isn't showing, so back has nothing to close. */
    @Test
    fun onePaneLeavesOnPhone() = onePaneLeaves()

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun onePaneLeavesOnNarrowFoldable() = onePaneLeaves()

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun closesTheDetailOfAPushedFeedBeforePoppingIt() {
        start()
        pick(HOME, "home post")
        compose.runOnIdle { navigator.goTo(FeedScreen("kotlin")) }
        settle()
        pick("kotlin", "kotlin post")
        back()
        compose.onNodeWithText("kotlin").assertIsDisplayed()
        compose.onNodeWithText(EMPTY).assertIsDisplayed()
        back()
        // The feed underneath still has its own post open, and back closes that next.
        compose.onNodeWithText("home post").assertIsDisplayed()
        back()
        compose.onNodeWithText(EMPTY).assertIsDisplayed()
        assertEquals(0, leftTab)
    }

    /** While a pushed feed is still sliding in, back is that feed's, not the covered one's. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun aCoveredFeedDoesNotTakeBackMidSlide() {
        start()
        pick(HOME, "home post")
        compose.runOnIdle { navigator.goTo(FeedScreen("kotlin")) }
        frame()
        compose.mainClock.advanceTimeBy(FRAMES_MS)
        back()
        compose.onNodeWithText("home post").assertIsDisplayed()
        assertEquals(0, leftTab)
    }

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun somethingOpenInTheDetailClosesFirst() {
        start()
        pick(HOME, "home post")
        compose.runOnIdle { finding.value = true }
        settle()
        back()
        assertFalse(finding.value)
        compose.onNodeWithText("home post").assertIsDisplayed()
        back()
        compose.onNodeWithText(EMPTY).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun keyboardBackClosesTheDetail() {
        start()
        pick(HOME, "home post")
        assertTrue(compose.runOnIdle { keys.dispatch(KeyCommand.Back) })
        settle()
        compose.onNodeWithText(EMPTY).assertIsDisplayed()
        assertFalse(compose.runOnIdle { keys.dispatch(KeyCommand.Back) })
    }

    /** The detail shrinks under a predictive back gesture; giving up restores it, finishing closes it. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun predictiveBackPreviewsTheClose() {
        start()
        pick(HOME, "home post")
        gesture()
        compose.onRoot().captureRoboImage(goldenPath("two_pane_back_preview"))
        compose.runOnUiThread { backDispatcher.dispatchOnBackCancelled() }
        settle()
        compose.onRoot().captureRoboImage(goldenPath("two_pane_back_cancelled"))
        gesture()
        compose.runOnUiThread { backDispatcher.onBackPressed() }
        settle()
        compose.onNodeWithText(EMPTY).assertIsDisplayed()
        assertEquals(0, leftTab)
        // Opened again, it's back at full size.
        pick(HOME, "home post")
        compose.onRoot().captureRoboImage(goldenPath("two_pane_back_cancelled"))
    }

    private fun closesTheDetailThenLeaves() {
        start()
        pick(HOME, "home post")
        compose.onNodeWithText("home post").assertIsDisplayed()
        back()
        compose.onNodeWithText(EMPTY).assertIsDisplayed()
        assertEquals(0, leftTab)
        back()
        assertEquals(1, leftTab)
    }

    private fun onePaneLeaves() {
        start()
        pick(HOME, "home post")
        compose.onNodeWithText("home post").assertDoesNotExist()
        back()
        assertEquals(1, leftTab)
    }

    private fun frame() {
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
    }

    private fun gesture() {
        compose.runOnUiThread {
            // A real finger position: Circuit reports no progress while the touch is at the origin.
            backDispatcher.dispatchOnBackStarted(BackEventCompat(1f, 400f, 0f, BackEventCompat.EDGE_LEFT))
            listOf(0.3f, 0.8f).forEach { backDispatcher.dispatchOnBackProgressed(BackEventCompat(1f + it * 200f, 400f, it, BackEventCompat.EDGE_LEFT)) }
        }
        frame()
        compose.mainClock.advanceTimeBy(FRAMES_MS)
        compose.waitForIdle()
    }

    private fun pick(feed: String, post: String) {
        compose.runOnIdle { open.getValue(feed)(post) }
        settle()
    }

    private fun back() {
        compose.runOnUiThread { backDispatcher.onBackPressed() }
        settle()
    }

    private fun settle() {
        // A frame first, so the paused clock has the change composed before time passes.
        frame()
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
    }

    private fun start() {
        compose.mainClock.autoAdvance = false
        val circuit = Circuit.Builder()
            .addPresenter<FeedScreen, Page> { screen, _, _ -> presenterOf(body = { Page((screen as FeedScreen).subreddit ?: HOME) }) }
            .addUi<FeedScreen, Page>(content = { state, modifier -> ListDetailPage(state.title, modifier) })
            .addPresenter<CommunitiesScreen, Page> { _, _, _ -> presenterOf(body = { Page("Communities") }) }
            .addUi<CommunitiesScreen, Page>(content = { state, modifier -> Text(state.title, modifier) })
            .build()
        compose.setContent {
            OrbitSurface(dark = false, pureBlack = false) {
                CircuitCompositionLocals(circuit) {
                    backDispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
                    ProvideNavigationBackDispatcher {
                        OrbitBackHandler(enabled = true, onBack = { leftTab++ })
                        CompositionLocalProvider(LocalKeyCommands provides keys) {
                            SharedElementTransitionLayout {
                                val stack = rememberTabStack(HomeTab.Posts)
                                navigator = rememberCircuitNavigator(stack, onRootPop = {}, enableBackHandler = false)
                                NavigableCircuitContent(navigator = navigator, navStack = stack, decoration = rememberTabNavDecoration(stack))
                            }
                        }
                    }
                }
            }
        }
        settle()
    }

    private data class Page(val title: String) : CircuitUiState

    @Composable
    private fun ListDetailPage(title: String, modifier: Modifier) {
        var selected by rememberSaveable { mutableStateOf<String?>(null) }
        open[title] = { selected = it }
        OrbitListDetail(
            detail = selected,
            onCloseDetail = { selected = null },
            emptyText = EMPTY,
            modifier = modifier,
            list = { Text(title, Modifier.padding(Dimens.space24), style = MaterialTheme.typography.displaySmall) },
            detailContent = { post ->
                OrbitBackHandler(enabled = finding.value, onBack = { finding.value = false })
                Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer),
                    content = { Text(post, Modifier.padding(Dimens.space24), style = MaterialTheme.typography.displaySmall) },
                )
            },
        )
    }

    private companion object {
        const val HOME = "Home"
        const val EMPTY = "Pick a post"
        const val SETTLE_MS = 2_000L
        const val FRAMES_MS = 64L

        /** A large foldable's inner screen in landscape, wide enough for two panes. */
        const val WIDE_FOLDABLE = "w882dp-h841dp-large-notlong-notround-any-420dpi-keyshidden-nonav"
    }
}
