package com.jassycliq.orbit.feature.home

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.github.takahirom.roborazzi.captureRoboImage
import com.jassycliq.orbit.core.designsystem.components.OrbitNavigation
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBarSize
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
import com.slack.circuit.runtime.screen.Screen
import com.slack.circuit.sharedelements.SharedElementTransitionLayout
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.robolectric.annotation.Config

/**
 * The Posts tab's stack ([TabStack]) under its real swipes and system back: the community list slides in from the
 * left of the default feed and out again, and is never where back leads.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
class SidePageNavigationScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var navigator: Navigator
    private lateinit var stack: TabStack
    private lateinit var backDispatcher: OnBackPressedDispatcher
    private var leftTab = 0

    @Test
    fun swipesShowAndHideTheListOnPhone() = swipesShowAndHideTheList()

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun swipesShowAndHideTheListOnFoldable() = swipesShowAndHideTheList()

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun swipesShowAndHideTheListOnTablet() = swipesShowAndHideTheList()

    /** A finger half way into the swipe: the feed slides off to the right of the list. */
    @Test
    fun listFollowsTheFinger() {
        start()
        compose.mainClock.autoAdvance = true // Paused, the clock would hold the touch events back.
        compose.onRoot().performTouchInput { down(centerLeft.copy(x = 8f)) }
        repeat(STEPS) {
            compose.onRoot().performTouchInput { moveBy(Offset(width / 2f / STEPS, 0f)) }
            compose.waitForIdle()
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(FRAMES_MS)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(goldenPath("side_page_swipe_half"))
        compose.onRoot().performTouchInput { up() }
    }

    @Test
    fun systemBackHidesTheListAndLeavesFromTheFeed() {
        start()
        compose.runOnIdle { navigator.goTo(CommunitiesScreen) }
        settle()
        compose.onNodeWithText(LIST).assertIsDisplayed()
        back()
        compose.onNodeWithText(HOME).assertIsDisplayed()
        assertEquals(0, leftTab)
        // On the feed, back isn't the stack's: it doesn't show the list.
        back()
        compose.onNodeWithText(HOME).assertIsDisplayed()
        assertEquals(1, leftTab)
    }

    @Test
    fun aPickedFeedGoesBackToTheDefaultOne() {
        start()
        compose.runOnIdle { navigator.goTo(CommunitiesScreen) }
        settle()
        compose.runOnIdle { navigator.goTo(FeedScreen("kotlin")) }
        settle()
        compose.onNodeWithText("kotlin").assertIsDisplayed()
        compose.runOnIdle { stack.popToRoot() }
        settle()
        compose.onNodeWithText(HOME).assertIsDisplayed()
    }

    private fun swipesShowAndHideTheList() {
        start()
        swipe(from = 0.05f, to = 0.8f)
        compose.onNodeWithText(LIST).assertIsDisplayed()
        swipe(from = 0.95f, to = 0.2f)
        compose.onNodeWithText(HOME).assertIsDisplayed()
    }

    private fun swipe(from: Float, to: Float) {
        compose.mainClock.autoAdvance = true
        compose.onRoot().performTouchInput { swipe(start = centerLeft.copy(x = width * from), end = centerLeft.copy(x = width * to)) }
        settle()
    }

    private fun back() {
        compose.runOnUiThread { backDispatcher.onBackPressed() }
        settle()
    }

    private fun settle() {
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
    }

    private fun start() {
        compose.mainClock.autoAdvance = false
        val circuit = Circuit.Builder()
            .addPresenter<FeedScreen, Page> { screen, _, _ -> presenterOf(body = { Page((screen as FeedScreen).subreddit ?: HOME, screen) }) }
            .addUi<FeedScreen, Page>(content = { state, modifier -> PageContent(state, modifier) })
            .addPresenter<CommunitiesScreen, Page> { screen, _, _ -> presenterOf(body = { Page(LIST, screen) }) }
            .addUi<CommunitiesScreen, Page>(content = { state, modifier -> PageContent(state, modifier) })
            .build()
        compose.setContent {
            OrbitSurface(dark = false, pureBlack = false) {
                CircuitCompositionLocals(circuit) {
                    backDispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
                    ProvideNavigationBackDispatcher {
                        OrbitBackHandler(enabled = true, onBack = { leftTab++ })
                        SharedElementTransitionLayout {
                            stack = rememberTabStack(HomeTab.Posts)
                            navigator = rememberCircuitNavigator(stack, onRootPop = {}, enableBackHandler = false)
                            NavigableCircuitContent(navigator = navigator, navStack = stack, decoration = rememberTabNavDecoration(stack))
                        }
                    }
                }
            }
        }
        settle()
    }

    private data class Page(val title: String, val screen: Screen) : CircuitUiState

    @Composable
    private fun PageContent(page: Page, modifier: Modifier) {
        Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            if (page.title == HOME) {
                OrbitTopBar(title = page.title, size = OrbitTopBarSize.Small, navigation = OrbitNavigation.Communities, onNavigate = {})
            } else {
                Text(page.title, style = MaterialTheme.typography.displaySmall)
            }
        }
    }

    private companion object {
        const val HOME = "Home"
        const val LIST = "Communities"
        const val SETTLE_MS = 2_000L
        const val FRAMES_MS = 64L
        const val STEPS = 6
    }
}
