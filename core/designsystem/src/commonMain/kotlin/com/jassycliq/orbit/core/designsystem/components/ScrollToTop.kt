package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import com.slack.circuit.foundation.LocalRecordLifecycle
import com.slack.circuit.runtime.ExperimentalCircuitApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.action_scroll_to_top
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Apollo's status-bar tap, Android style: re-tapping the tab you're on (at its first screen) or tapping an empty
 * part of the top bar scrolls the screen's main list to the top; doing it again right away goes back to where
 * you were. The tab shell provides one host per tab; each screen's list joins it with [ScrollToTopEffect].
 */
@Stable
class ScrollToTopHost {
    // Last registered wins: the screen on top of the tab. A screen joins only while it's the one on show.
    private val targets = mutableStateListOf<ScrollToTopTarget>()

    internal fun register(target: ScrollToTopTarget) {
        targets.remove(target)
        targets.add(target)
    }

    internal fun unregister(target: ScrollToTopTarget) {
        targets.remove(target)
    }

    /** Scrolls the showing screen's list to the top, or back to the saved spot; false when no list joined. */
    fun scrollToTop(): Boolean {
        val target = targets.lastOrNull() ?: return false
        target.toggle()
        return true
    }
}

/** The tab's [ScrollToTopHost]; null outside the tab shell (full-window screens, tests). */
val LocalScrollToTopHost = staticCompositionLocalOf<ScrollToTopHost?> { null }

/** Where a list sits: the first visible item and how far into it. */
data class ListPosition(val index: Int, val offset: Int) {
    val isTop: Boolean get() = index == 0 && offset == 0
}

/** What a scroll-to-top request does, from where the list is and the spot saved by the last request. */
sealed interface ScrollToTopStep {
    /** Go to the top and remember [from], so the next request can come back. */
    data class ToTop(val from: ListPosition) : ScrollToTopStep

    /** Already at the top after a jump: go back to [to]. */
    data class Return(val to: ListPosition) : ScrollToTopStep

    /** At the top with nowhere to return to. */
    data object Stay : ScrollToTopStep

    companion object {
        fun next(current: ListPosition, saved: ListPosition?): ScrollToTopStep = when {
            !current.isTop -> ToTop(current)
            saved != null && !saved.isTop -> Return(saved)
            else -> Stay
        }
    }
}

/** Items to jump over instantly before the animated part of a long scroll to the top, so it doesn't crawl. */
private const val ANIMATED_ITEMS = 8

internal class ScrollToTopTarget(private val state: LazyListState, private val scope: CoroutineScope) {
    private var saved: ListPosition? = null
    private var moving = false

    fun toggle() {
        val current = ListPosition(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
        when (val step = ScrollToTopStep.next(current, saved)) {
            is ScrollToTopStep.ToTop -> move {
                saved = step.from
                if (step.from.index > ANIMATED_ITEMS) state.scrollToItem(ANIMATED_ITEMS)
                state.animateScrollToItem(0)
            }
            is ScrollToTopStep.Return -> move {
                saved = null
                state.animateScrollToItem(step.to.index, step.to.offset)
            }
            ScrollToTopStep.Stay -> Unit
        }
    }

    private fun move(block: suspend () -> Unit) {
        scope.launch {
            moving = true
            try {
                block()
            } finally {
                moving = false
            }
        }
    }

    /** The user scrolled away from the top on their own: the saved spot no longer applies. */
    suspend fun forgetOnManualScroll() {
        snapshotFlow { state.firstVisibleItemIndex == 0 && state.firstVisibleItemScrollOffset == 0 }
            .collect { atTop -> if (!atTop && !moving) saved = null }
    }
}

/**
 * Makes [state] the list that [LocalScrollToTopHost] scrolls while this screen is the one on show. Call it once
 * per screen, with its main list.
 */
@OptIn(ExperimentalCircuitApi::class)
@Composable
fun ScrollToTopEffect(state: LazyListState) {
    val host = LocalScrollToTopHost.current ?: return
    val lifecycle = LocalRecordLifecycle.current
    // Scrolling is UI animation, so the list's own scope runs it.
    val scope = rememberCoroutineScope()
    val target = remember(state, scope) { ScrollToTopTarget(state, scope) }
    val showing = lifecycle.isActive && lifecycle.isVisible
    DisposableEffect(host, target, showing) {
        if (showing) host.register(target)
        onDispose { host.unregister(target) }
    }
    LaunchedEffect(target) { target.forgetOnManualScroll() }
}

/**
 * The top bar's stand-in for Apollo's status-bar tap: a tap on the bar that no button takes scrolls the screen's
 * list to the top (and again, back). TalkBack gets it as a custom action.
 */
@Composable
internal fun Modifier.scrollToTopOnTap(): Modifier {
    val host = LocalScrollToTopHost.current ?: return this
    val label = stringResource(Res.string.action_scroll_to_top)
    val tap = rememberThrottleFirst { host.scrollToTop() }
    return this
        .pointerInput(host) { detectTapGestures(onTap = { tap() }) }
        .semantics { customActions = listOf(CustomAccessibilityAction(label) { host.scrollToTop() }) }
}
