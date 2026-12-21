package com.jassycliq.orbit.feature.home

import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.jassycliq.orbit.core.designsystem.components.orbitSharedBounds
import com.jassycliq.orbit.core.navigation.ProvideNavigationBackDispatcher
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.goldenPath
import com.jassycliq.orbit.feature.settings.screen.SettingsCategory
import com.jassycliq.orbit.feature.settings.screen.SettingsCategoryScreen
import com.jassycliq.orbit.feature.settings.screen.SettingsScreen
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
 * A tab's own slide ([TabSlideNavDecoration]) with a shared title on both screens, frozen part of the way:
 * on a tap the title flies from its row into the page header; under a finger it sits as far along as the
 * screens. CircuitX's slide-over threw the title across the screen in both cases.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
class TabSlideNavigationScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var navigator: Navigator
    private lateinit var backDispatcher: OnBackPressedDispatcher

    /** A tap opens the page: the title is mid-flight from the row toward the header. */
    @Test
    fun tapPushMidFlight() {
        start()
        compose.runOnIdle { navigator.goTo(PAGE) }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(MID_FLIGHT_MS)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(goldenPath("tab_slide_tap_push_mid_flight"))
    }

    /** A finger a third of the way into a back swipe: the screens and the title are a third of the way home. */
    @Test
    fun swipeBackFollowsFinger() {
        start()
        compose.runOnIdle { navigator.goTo(PAGE) }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        // Paused, the clock would hold the touch events back.
        compose.mainClock.autoAdvance = true
        compose.onRoot().performTouchInput { down(centerLeft.copy(x = 8f)) }
        // One move a frame, as a finger would.
        repeat(STEPS) {
            compose.onRoot().performTouchInput { moveBy(Offset(width / 3f / STEPS, 0f)) }
            compose.waitForIdle()
        }
        compose.mainClock.autoAdvance = false
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(FRAMES_MS)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(goldenPath("tab_slide_swipe_back_third"))
        compose.onRoot().performTouchInput { up() }
    }

    /** Releasing past half way goes back; the forward swipe brings the page again. */
    @Test
    fun swipesGoBackAndForward() {
        start()
        compose.runOnIdle { navigator.goTo(PAGE) }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.mainClock.autoAdvance = true // Paused, the clock would hold the touch events back.
        compose.onRoot().performTouchInput { swipe(start = centerLeft.copy(x = 8f), end = centerLeft.copy(x = width * 0.8f)) }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.onNodeWithText(LIST_TITLE).assertIsDisplayed()
        compose.onRoot().performTouchInput { swipe(start = centerRight.copy(x = width - 8f), end = centerLeft.copy(x = width * 0.2f)) }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.onNodeWithText(PAGE_BODY).assertIsDisplayed()
    }

    /**
     * A system predictive back (the edge gesture on Android 14+) drags the page part way, then lets go:
     * the screen underneath comes back without the slide's scrim. It used to keep the scrim, so a tab's
     * root looked dimmed until it was recomposed.
     */
    @Test
    fun predictiveBackLeavesNoScrim() {
        start()
        val background = compose.onRoot().captureToImage().asAndroidBitmap().getPixel(SAMPLE_X, SAMPLE_Y)
        compose.runOnIdle { navigator.goTo(PAGE) }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.runOnUiThread {
            backDispatcher.dispatchOnBackStarted(BackEventCompat(0f, 0f, 0f, BackEventCompat.EDGE_LEFT))
            listOf(0.2f, 0.4f, 0.6f).forEach { backDispatcher.dispatchOnBackProgressed(BackEventCompat(0f, 0f, it, BackEventCompat.EDGE_LEFT)) }
        }
        compose.mainClock.advanceTimeBy(FRAMES_MS)
        compose.runOnUiThread { backDispatcher.onBackPressed() }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.onNodeWithText(LIST_TITLE).assertIsDisplayed()
        compose.onRoot().captureRoboImage(goldenPath("tab_slide_predictive_back_settled"))
        assertEquals(background, compose.onRoot().captureToImage().asAndroidBitmap().getPixel(SAMPLE_X, SAMPLE_Y))
    }

    /**
     * Back swiped while the page is still sliding in: the page goes back out from where it is. The swipe used
     * to wait for the push to finish, and the pop waited behind it.
     */
    @Test
    fun predictiveBackWhilePushingTurnsAround() {
        start()
        compose.runOnIdle { navigator.goTo(PAGE) }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(FRAMES_MS)
        back(0.1f, 0.2f, 0.3f)
        repeat(TURN_FRAMES) {
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
        }
        compose.onNodeWithText(LIST_TITLE).assertIsDisplayed()
        compose.onNodeWithText(PAGE_BODY).assertDoesNotExist()
    }

    private fun bg() = compose.onRoot().captureToImage().asAndroidBitmap().getPixel(SAMPLE_X, SAMPLE_Y)

    private fun back(vararg progress: Float, complete: Boolean = true) {
        compose.runOnUiThread {
            backDispatcher.dispatchOnBackStarted(BackEventCompat(0f, 0f, 0f, BackEventCompat.EDGE_LEFT))
            progress.forEach { backDispatcher.dispatchOnBackProgressed(BackEventCompat(0f, 0f, it, BackEventCompat.EDGE_LEFT)) }
        }
        compose.mainClock.advanceTimeBy(FRAMES_MS)
        compose.runOnUiThread { if (complete) backDispatcher.onBackPressed() else backDispatcher.dispatchOnBackCancelled() }
    }

    private fun start() {
        compose.mainClock.autoAdvance = false
        val circuit = Circuit.Builder()
            .addPresenter<SettingsScreen, Ui> { _, _, _ -> presenterOf(body = { Ui }) }
            .addUi<SettingsScreen, Ui>(content = { _, modifier -> ListScreen(modifier) })
            .addPresenter<SettingsCategoryScreen, Ui> { _, _, _ -> presenterOf(body = { Ui }) }
            .addUi<SettingsCategoryScreen, Ui>(content = { _, modifier -> PageScreen(modifier) })
            .build()
        compose.setContent {
            OrbitSurface(dark = false, pureBlack = false) {
                CircuitCompositionLocals(circuit) {
                    backDispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
                    // As in the app: the tab's navigator leaves back to the decoration's predictive handler.
                    ProvideNavigationBackDispatcher {
                        SharedElementTransitionLayout {
                            val stack = rememberSaveableNavStack(SettingsScreen)
                            navigator = rememberCircuitNavigator(stack, onRootPop = {}, enableBackHandler = false)
                            val decoration = rememberTabNavDecoration(stack)
                            NavigableCircuitContent(navigator = navigator, navStack = stack, decoration = decoration)
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(SETTLE_MS)
    }

    private data object Ui : CircuitUiState

    @Composable
    private fun ListScreen(modifier: Modifier) {
        Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp)) {
            Text(LIST_TITLE, style = MaterialTheme.typography.displaySmall)
            Box(
                Modifier.padding(top = 240.dp),
                content = { Text(PAGE_TITLE, style = MaterialTheme.typography.titleMedium, modifier = Modifier.orbitSharedBounds(TITLE_KEY)) },
            )
        }
    }

    @Composable
    private fun PageScreen(modifier: Modifier) {
        Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp)) {
            Text(PAGE_TITLE, style = MaterialTheme.typography.displaySmall, modifier = Modifier.orbitSharedBounds(TITLE_KEY))
            Text(PAGE_BODY, modifier = Modifier.padding(top = 24.dp))
        }
    }

    private companion object {
        val PAGE = SettingsCategoryScreen(SettingsCategory.General)
        const val TITLE_KEY = "title"
        const val LIST_TITLE = "Settings"
        const val PAGE_TITLE = "General"
        const val PAGE_BODY = "Hide bars on scroll"
        const val SETTLE_MS = 2_000L
        const val MID_FLIGHT_MS = 112L
        const val FRAMES_MS = 64L
        const val STEPS = 6
        const val TURN_FRAMES = 40
        const val SAMPLE_X = 600
        const val SAMPLE_Y = 1600
    }
}
