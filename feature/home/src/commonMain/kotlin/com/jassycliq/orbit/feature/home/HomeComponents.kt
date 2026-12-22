package com.jassycliq.orbit.feature.home

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import com.jassycliq.orbit.core.designsystem.components.FoldMotion
import com.jassycliq.orbit.core.navigation.OpenDetails
import com.jassycliq.orbit.core.navigation.rememberOpenDetails
import com.jassycliq.orbit.core.designsystem.components.rememberFoldMotion
import com.jassycliq.orbit.core.navigation.LocalNavigationGestures
import com.slack.circuit.foundation.NavDecoration
import kotlin.math.abs
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.jassycliq.orbit.core.designsystem.components.OrbitBottomSheet
import com.jassycliq.orbit.core.navigation.FullWindowScreen
import com.jassycliq.orbit.feature.communities.screen.CommunitySwitcherScreen
import com.slack.circuit.foundation.CircuitContent
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.foundation.rememberCircuitNavigator
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.navigation.NavStack
import com.slack.circuit.runtime.screen.Screen

/** One saveable back stack per tab, each rooted at its tab's screen, kept while you switch tabs. */
@Composable
internal fun rememberTabStacks(): Map<HomeTab, TabStack> =
    HomeTab.entries.associateWith { tab -> key(tab, block = { rememberTabStack(tab) }) }

/**
 * The navigator for one tab's [stack]. Screens push onto the tab; [FullWindowScreen]s go to [openFullWindow]
 * (the app's stack, over the tab bar); popping the tab's root calls [onRootPop].
 */
@Composable
internal fun rememberTabNavigator(
    stack: NavStack<out NavStack.Record>,
    openFullWindow: (Screen) -> Unit,
    onRootPop: () -> Unit,
): Navigator {
    val currentOpenFullWindow by rememberUpdatedState(openFullWindow)
    val tabNavigator = rememberCircuitNavigator(navStack = stack, onRootPop = { onRootPop() }, enableBackHandler = false)
    return remember(tabNavigator) {
        object : Navigator by tabNavigator {
            override fun goTo(screen: Screen): Boolean {
                if (screen !is FullWindowScreen) return tabNavigator.goTo(screen)
                currentOpenFullWindow(screen)
                return true
            }
        }
    }
}

/**
 * How a tab's screens move: Apollo's full-width pans. Swipe right anywhere to go back, and left to go forward
 * to the screen you just swiped away from (kept until you open something new). A drag that a row's swipe
 * actions or a horizontal list takes stays theirs, and a direction with nowhere to go is left alone. Off with
 * "Disable Navigation Gestures" and while the keyboard is up (text fields need horizontal drags); system back
 * and predictive back drive the same slide either way, except on the tab's own root ([stack]'s): back leaves
 * the tab there, even with a side page to swipe to. [fold] and [details] are the shell's.
 */
@Composable
internal fun rememberTabNavDecoration(
    stack: NavStack<out NavStack.Record>,
    fold: FoldMotion = rememberFoldMotion(open = true),
    details: OpenDetails = rememberOpenDetails(),
): NavDecoration = remember(stack, fold, details) {
    TabSlideNavDecoration(
        rootKey = { stack.rootRecord?.key },
        arrangement = { (stack as? TabStack)?.arrangement ?: 0 },
        fold = fold,
        details = details,
        swipeEnabled = { LocalNavigationGestures.current && WindowInsets.ime.getBottom(LocalDensity.current) == 0 },
    )
}

/**
 * Apollo's tab bar swipe: press a tab and slide along the bar to switch to the tab under your finger. Each item
 * records where it sits; the item the drag started on follows the finger (it keeps getting the pointer even
 * outside its bounds) and picks the nearest item along the bar.
 */
@Stable
internal class TabBarDrag {
    private val items = mutableMapOf<HomeTab, LayoutCoordinates>()

    fun place(tab: HomeTab, coordinates: LayoutCoordinates) {
        items[tab] = coordinates
    }

    /** The tab nearest [rootPosition] along the bar ([horizontal]) or the rail. */
    fun tabAt(rootPosition: Offset, horizontal: Boolean): HomeTab? = items.entries
        .filter { it.value.isAttached }
        .minByOrNull { (_, coordinates) ->
            val center = coordinates.localToRoot(Offset(coordinates.size.width / 2f, coordinates.size.height / 2f))
            if (horizontal) abs(center.x - rootPosition.x) else abs(center.y - rootPosition.y)
        }?.key

    fun coordinatesOf(tab: HomeTab): LayoutCoordinates? = items[tab]?.takeIf { it.isAttached }
}

/**
 * Lets a drag that starts on [tab]'s item slide across the bar ([horizontal]) or rail, calling [onDragTo] for
 * each tab it lands on. A plain tap or long-press still reaches the item: the drag only takes over once the
 * finger passes the touch slop along the bar, and then cancels the item's own press.
 */
internal fun Modifier.dragAcrossTabs(tab: HomeTab, drag: TabBarDrag, horizontal: Boolean, onDragTo: (HomeTab) -> Unit): Modifier =
    this
        .onGloballyPositioned { drag.place(tab, it) }
        .pointerInput(drag, horizontal) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var change = awaitSlopAlongBar(down.id, horizontal, viewConfiguration.touchSlop) ?: return@awaitEachGesture
                var current = tab
                while (true) {
                    // Every event counts, the lift included: a fast swipe can arrive as a few big moves.
                    val origin = drag.coordinatesOf(tab) ?: break
                    val target = drag.tabAt(origin.localToRoot(change.position), horizontal)
                    if (target != null && target != current) {
                        current = target
                        onDragTo(target)
                    }
                    if (!change.pressed) break
                    change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    change.consume()
                }
            }
        }

/**
 * The change that moves the pointer past [touchSlop] along the bar; null if it lifts first or something else
 * takes it.
 */
private suspend fun AwaitPointerEventScope.awaitSlopAlongBar(pointerId: PointerId, horizontal: Boolean, touchSlop: Float): PointerInputChange? {
    var total = Offset.Zero
    while (true) {
        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == pointerId } ?: return null
        if (change.changedToUpIgnoreConsumed() || change.isConsumed) return null
        total += change.positionChange()
        if (abs(if (horizontal) total.x else total.y) > touchSlop) {
            change.consume()
            return change
        }
    }
}

/** The Jump Bar in a sheet: a picked feed goes to [onOpen]; closing it calls [onDismiss]. */
@Composable
internal fun FeedSwitcherSheet(onOpen: (Screen) -> Unit, onDismiss: () -> Unit) {
    OrbitBottomSheet(onDismiss = onDismiss, fullHeight = true) {
        CircuitContent(
            screen = CommunitySwitcherScreen,
            onNavEvent = { event -> if (event is NavEvent.GoTo) onOpen(event.screen) else onDismiss() },
        )
    }
}
