package com.jassycliq.orbit.feature.home

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.jassycliq.orbit.core.designsystem.components.LocalFoldAnimation
import com.jassycliq.orbit.core.designsystem.components.OrbitListDetail
import com.jassycliq.orbit.core.designsystem.components.OrbitSharedElementLayout
import com.jassycliq.orbit.core.designsystem.components.OverlayUnderlay
import com.jassycliq.orbit.core.designsystem.components.SharedRow
import com.jassycliq.orbit.core.designsystem.components.SharedRowElement
import com.jassycliq.orbit.core.designsystem.components.orbitSharedElement
import com.jassycliq.orbit.core.designsystem.components.orbitSharedPage
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.AccountList
import com.jassycliq.orbit.core.model.FoldAnimation
import com.jassycliq.orbit.core.navigation.ProvideNavigationBackDispatcher
import com.jassycliq.orbit.core.navigation.rememberCarried
import com.jassycliq.orbit.core.navigation.rememberCarriedSaveable
import com.jassycliq.orbit.core.navigation.rememberOpenDetail
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.goldenPath
import com.jassycliq.orbit.feature.inbox.screen.InboxScreen
import com.jassycliq.orbit.feature.inbox.screen.MessageThreadScreen
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.CircuitContent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.presenter.presenterOf
import com.slack.circuit.runtime.screen.Screen
import com.slack.circuit.sharedelements.ProvideAnimatedTransitionScope
import com.slack.circuit.sharedelements.SharedElementTransitionScope.AnimatedScope.Navigation
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.robolectric.annotation.Config

/** Folding and unfolding the real tab shell with a conversation open: it stays open, and the layouts move as one. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Config(qualifiers = "w1100dp-h1300dp-xlarge-notlong-notround-any-mdpi-keyshidden-nonav")
class FoldScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    private val size = mutableStateOf(COVER)
    private val animation = mutableStateOf(FoldAnimation.SlideOpen)
    private lateinit var backDispatcher: OnBackPressedDispatcher
    private lateinit var open: (Screen) -> Unit
    private lateinit var listState: LazyListState
    private lateinit var detailState: LazyListState
    private val viewing = mutableStateOf(false)
    private var loads = 0

    @Test
    fun keepsTheConversationOpenAcrossFolds() {
        start(COVER)
        scroll({ listState }, 20)
        pick()
        scroll({ detailState }, 30)
        repeat(2) {
            resize(INNER)
            settle()
            compose.onNodeWithText("Row 20").assertIsDisplayed()
            compose.onNodeWithText("Message 30").assertIsDisplayed()
            resize(COVER)
            settle()
            compose.onNodeWithText("Row 20").assertDoesNotExist()
            compose.onNodeWithText("Message 30").assertIsDisplayed()
        }
        // The same conversation all along: loaded once, and one step back to the list.
        assertEquals(1, loads)
        back()
        compose.onNodeWithText("Row 20").assertIsDisplayed()
        compose.onNodeWithText("Message 30").assertDoesNotExist()
    }

    @Test
    fun keepsTheConversationOpenOnTablet() {
        start(TABLET)
        pick()
        // Split screen, then the whole tablet again.
        resize(DpSize(500.dp, TABLET.height))
        settle()
        compose.onNodeWithText("Message 0").assertIsDisplayed()
        resize(TABLET)
        settle()
        compose.onNodeWithText("Row 0").assertIsDisplayed()
        compose.onNodeWithText("Message 0").assertIsDisplayed()
        back()
        compose.onNodeWithText("Message 0").assertDoesNotExist()
    }

    /** Too narrow for two panes even unfolded: the conversation is a page on both screens. */
    @Test
    fun staysAPageOnNarrowFoldable() {
        start(COVER)
        pick()
        resize(DpSize(673.dp, 841.dp))
        settle()
        compose.onNodeWithText("Message 0").assertIsDisplayed()
        compose.onNodeWithText("Row 0").assertDoesNotExist()
        back()
        compose.onNodeWithText("Row 0").assertIsDisplayed()
    }

    @Test
    fun slidesOpen() = shootBothWays("slide")

    @Test
    fun settlesIn() = shootBothWays("settle", FoldAnimation.SettleIn)

    @Test
    fun opensLikeABook() = shootBothWays("book", FoldAnimation.Book)

    /** Nothing moves: the first frame is already the new layout at rest. */
    @Test
    fun appearsWithoutAnimation() {
        animation.value = FoldAnimation.None
        start(COVER)
        pick()
        resize(INNER)
        shoot("fold_open_rest")
        settle()
        shoot("fold_open_rest")
        resize(COVER)
        shoot("fold_closed_rest")
        settle()
        shoot("fold_closed_rest")
    }

    /** Folding again part way through an unfold goes on from there instead of starting over. */
    @Test
    fun turnsAroundHalfWay() {
        start(COVER)
        pick()
        resize(INNER)
        frames(6)
        resize(COVER)
        shoot("fold_turned_around")
        settle()
        shoot("fold_closed_rest")
    }

    /** Swiping or stepping back while the page still slides out takes over right away. */
    @Test
    fun takesBackWhileFolding() {
        start(INNER)
        pick()
        resize(COVER)
        frames(3)
        back()
        compose.onNodeWithText("Row 0").assertIsDisplayed()
        compose.onNodeWithText("Message 0").assertDoesNotExist()
    }

    /** With the media viewer over the shell, which rearranges underneath: closing it lands in the new layout. */
    @Test
    fun foldsUnderTheMediaViewer() {
        start(COVER)
        pick()
        view(true)
        resize(INNER)
        settle()
        view(false)
        shoot("fold_open_rest")
        view(true)
        resize(COVER)
        settle()
        view(false)
        shoot("fold_closed_rest")
    }

    private fun view(open: Boolean) {
        compose.runOnIdle { viewing.value = open }
        settle()
    }

    private fun shootBothWays(name: String, animation: FoldAnimation = FoldAnimation.SlideOpen) {
        this.animation.value = animation
        start(COVER)
        pick()
        resize(INNER)
        shoot("fold_${name}_open_start")
        frames(MID_FRAMES)
        shoot("fold_${name}_open_middle")
        settle()
        shoot("fold_open_rest")
        resize(COVER)
        shoot("fold_${name}_close_start")
        frames(MID_FRAMES)
        shoot("fold_${name}_close_middle")
        settle()
        shoot("fold_closed_rest")
    }

    private fun shoot(name: String) = compose.onNodeWithTag("window").captureRoboImage(goldenPath(name))

    private fun scroll(list: () -> LazyListState, to: Int) {
        compose.runOnIdle { runBlocking { list().scrollToItem(to) } }
        settle()
    }

    private fun pick() {
        compose.runOnIdle { open(MessageThreadScreen("t1")) }
        settle()
    }

    private fun back() {
        compose.runOnUiThread { backDispatcher.onBackPressed() }
        settle()
    }

    /** The new size with the first frame drawn in it. */
    private fun resize(to: DpSize) {
        compose.runOnUiThread {
            size.value = to
            Snapshot.sendApplyNotifications()
        }
        frames(1)
    }

    private fun frames(count: Int) = repeat(count) {
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
    }

    private fun settle() {
        frames(1)
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
    }

    private class Loaded

    private data class Page(val screen: Screen? = null) : CircuitUiState

    private fun start(at: DpSize) {
        size.value = at
        compose.mainClock.autoAdvance = false
        val circuit = Circuit.Builder()
            .addPresenter<InboxScreen, Page> { _, navigator, _ ->
                presenterOf(
                    body = {
                        val detail = rememberOpenDetail()
                        open = { if (size.value.width >= 840.dp) detail.screen = it else navigator.goTo(it) }
                        close = { detail.screen = null }
                        Page(detail.screen)
                    },
                )
            }
            .addUi<InboxScreen, Page>(content = { state, modifier -> Inbox(state.screen, modifier) })
            .addPresenter<MessageThreadScreen, Page> { _, _, _ ->
                presenterOf(
                    body = {
                        rememberCarried { Loaded().also { loads++ } }
                        Page()
                    },
                )
            }
            .addUi<MessageThreadScreen, Page>(content = { _, modifier -> Conversation(modifier) })
            .build()
        compose.setContent {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
                Box(Modifier.requiredSize(size.value).testTag("window")) {
                    OrbitSurface(dark = false, pureBlack = false) {
                        CircuitCompositionLocals(circuit) {
                            backDispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
                            ProvideNavigationBackDispatcher {
                                CompositionLocalProvider(LocalFoldAnimation provides animation.value) {
                                    OrbitSharedElementLayout {
                                        // As in the app, where the media viewer opens over the shell.
                                        OverlayUnderlay(
                                            covered = updateTransition(if (viewing.value) EnterExitState.PostExit else EnterExitState.Visible),
                                            content = { HomeUi(HomeState(HomeTab.Inbox, "k", "me", AccountList(), false, false, 0, eventSink = {})) },
                                        )
                                        AnimatedVisibility(
                                            visible = viewing.value,
                                            content = { ProvideAnimatedTransitionScope(Navigation, this, content = { Viewer() }) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        settle()
    }

    private lateinit var close: () -> Unit

    @Composable
    private fun Inbox(detail: Screen?, modifier: Modifier) = OrbitListDetail(
        detail = detail,
        onCloseDetail = { close() },
        modifier = modifier,
        list = { twoPane ->
            listState = rememberLazyListState()
            // Its first row has the picture the conversation shows too, so the two could fly to each other.
            Rows(
                name = "Row", // not-ui-text: test
                state = listState,
                modifier = Modifier.background(MaterialTheme.colorScheme.surface),
                picture = {
                    SharedRow(
                        openInPane = if (twoPane) detail != null else null,
                        card = "card",
                        content = { SharedRowElement("picture", content = { Picture() }) },
                    )
                },
            )
        },
        detailContent = { CircuitContent(it) },
    )

    @Composable
    private fun Conversation(modifier: Modifier) {
        detailState = rememberCarriedSaveable("list", LazyListState.Saver) { LazyListState() }
        Rows(
            name = "Message", // not-ui-text: test
            state = detailState,
            modifier = modifier.orbitSharedPage("card").background(MaterialTheme.colorScheme.primaryContainer),
            picture = { Picture(Modifier.orbitSharedElement("picture")) },
        )
    }

    @Composable
    private fun Rows(name: String, state: LazyListState, modifier: Modifier, picture: @Composable () -> Unit) = LazyColumn(modifier.fillMaxSize(), state) {
        items(60, itemContent = { if (it == 1) picture() else Text("$name $it", Modifier.padding(Dimens.space24), style = MaterialTheme.typography.headlineSmall) })
    }

    @Composable
    private fun Viewer() = Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim),
        contentAlignment = Alignment.Center,
        content = { Picture(Modifier.orbitSharedElement("picture")) },
    )

    @Composable
    private fun Picture(modifier: Modifier = Modifier) = Box(modifier.padding(Dimens.space8).size(48.dp).background(MaterialTheme.colorScheme.tertiary))

    private companion object {
        // A Galaxy Z Fold8's two screens at 420 dpi.
        val COVER = DpSize(475.dp, 751.dp)
        val INNER = DpSize(932.dp, 704.dp)
        val TABLET = DpSize(1100.dp, 800.dp)
        const val MID_FRAMES = 5
    }
}
