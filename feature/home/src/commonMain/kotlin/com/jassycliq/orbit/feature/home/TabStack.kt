package com.jassycliq.orbit.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import com.jassycliq.orbit.core.navigation.OpenDetails
import com.jassycliq.orbit.core.navigation.PaneDetailScreen
import com.jassycliq.orbit.core.navigation.PaneListScreen
import com.jassycliq.orbit.core.navigation.AccountFreeScreen
import com.slack.circuit.foundation.navstack.rememberSaveableNavStack
import com.slack.circuit.runtime.navigation.NavStack
import com.slack.circuit.runtime.navigation.NavStackList
import com.slack.circuit.runtime.navigation.isAtRoot
import com.slack.circuit.runtime.navigation.navStackListOf
import com.slack.circuit.runtime.screen.Screen

/** The saveable back stack of [tab], with its side page if it has one. */
@Composable
internal fun rememberTabStack(tab: HomeTab): TabStack {
    val main = rememberSaveableNavStack(root = tab.screen)
    val side = tab.sidePage?.let { rememberSaveableNavStack(root = it) }
    val sideShowing = rememberSaveable { mutableStateOf(false) }
    return remember(main, side) { TabStack(main, side, sideShowing, tab.opensBesideSidePage) }
}

/**
 * A tab's back stack ([main], rooted at the tab's first screen) with an optional page beside it ([side]). To the
 * decoration they're one row of screens, `side… | root, pushed…`, so the same swipes that go back and forward
 * also show the side page from the root and hide it again.
 *
 * The side page isn't part of the way back, though: [rootRecord] is the main root, so that is where re-tapping
 * the tab goes and where system back leaves the tab. Back on the side page hides it.
 *
 * Screens opened from the side page stay on its side, so back returns to it, except those that [opensOnMain]
 * picks (a feed): they open over the tab's root.
 */
@Stable
internal class TabStack(
    private val main: NavStack<out NavStack.Record>,
    private val side: NavStack<out NavStack.Record>?,
    sideShowing: MutableState<Boolean>,
    private val opensOnMain: (Screen) -> Boolean,
) : NavStack<NavStack.Record> {
    // Only while the main stack is at its root: that's the screen next to the side page.
    private var sideShowing by sideShowing

    /** Keys of screens whose account isn't the one in use anymore. */
    private val leftBehind = mutableSetOf<String>()

    /** Goes up when [arrange] moves a screen: a change of layout, not a step back or forward to slide to. */
    var arrangement by mutableIntStateOf(0)
        private set

    private val showing: NavStack<out NavStack.Record> get() = side?.takeIf { sideShowing } ?: main

    override val size: Int get() = main.size + (side?.size ?: 0)
    override val topRecord: NavStack.Record? get() = main.topRecord
    override val currentRecord: NavStack.Record? get() = showing.currentRecord
    override val rootRecord: NavStack.Record? get() = main.rootRecord

    override fun push(screen: Screen): Boolean = Snapshot.withMutableSnapshot {
        when {
            side != null && screen == side.rootRecord?.screen -> {
                val moved = currentRecord !== side.rootRecord
                while (!main.isAtRoot) main.backward()
                while (!side.isAtRoot) side.backward()
                sideShowing = true
                moved
            }
            sideShowing && opensOnMain(screen) -> {
                hideSide()
                // Picking the root's own feed only uncovers it.
                if (screen != main.rootRecord?.screen) main.push(screen)
                true
            }
            else -> showing.push(screen)
        }
    }

    /** Circuit opens screens with [push] of a screen; a record's own key isn't kept. */
    override fun push(record: NavStack.Record): Boolean = push(record.screen)

    override fun pop(): NavStack.Record? = Snapshot.withMutableSnapshot {
        val popped = if (side != null && sideShowing && side.isAtRoot) side.currentRecord.also { hideSide() } else showing.pop()
        showing.dropLeftBehind()
        popped
    }

    override fun forward(): Boolean = when {
        showing.forward() -> true
        sideShowing -> true.also { sideShowing = false }
        else -> false
    }

    override fun backward(): Boolean = when {
        showing.backward() -> true.also { showing.dropLeftBehind() }
        side != null && !sideShowing -> true.also { sideShowing = true }
        else -> false
    }

    /** Back to the tab's first screen, dropping what's open over it and on the side page. */
    fun popToRoot() = Snapshot.withMutableSnapshot {
        if (sideShowing) hideSide()
        while (!main.isAtRoot) main.pop()
    }

    /**
     * Closes the screens that belong to the account being left: all but the tab's first ones and
     * [AccountFreeScreen]s. One under a screen that stays (Add account, opened from a post) goes when that closes.
     */
    fun leaveAccount() = Snapshot.withMutableSnapshot {
        listOfNotNull(main, side).forEach { row ->
            row.rootToTop().drop(1).filterNot { it.screen is AccountFreeScreen }.forEach { leftBehind += it.key }
            row.dropLeftBehind()
        }
    }

    /**
     * The window now shows lists with their details beside them ([twoPane]), or one screen at a time: moves the detail
     * on show accordingly, so it stays open. A page over the list that opens it goes into that list's pane; what's open
     * in the pane becomes a page over the list. False when there was nothing to move.
     */
    fun arrange(twoPane: Boolean, details: OpenDetails): Boolean = Snapshot.withMutableSnapshot {
        val current = currentRecord
        val moved = current != null && if (twoPane) moveBeside(current, details) else moveToPage(current, details)
        if (moved) arrangement++
        moved
    }

    private fun moveBeside(page: NavStack.Record, details: OpenDetails): Boolean {
        val detail = page.screen as? PaneDetailScreen ?: return false
        val row = showing.rootToTop()
        val list = row.getOrNull(row.indexOfFirst { it.key == page.key } - 1) ?: return false
        if (!list.opensBeside(detail)) return false
        showing.pop()
        details.moveBeside(page.key, list.key, detail.opened(inPane = true))
        return true
    }

    private fun moveToPage(list: NavStack.Record, details: OpenDetails): Boolean {
        val detail = details.beside(list.key).screen as? PaneDetailScreen ?: return false
        if (!list.opensBeside(detail) || !showing.push(detail.opened(inPane = false))) return false
        currentRecord?.let { details.moveToPage(list.key, it.key) }
        return true
    }

    /** Drops [leftBehind] screens from the top, forward ones included, and stays where it was if that's still there. */
    private fun NavStack<out NavStack.Record>.dropLeftBehind() {
        if (leftBehind.isEmpty()) return
        val before = currentRecord?.key
        while (forward()) Unit
        while (!isAtRoot && topRecord?.key in leftBehind) pop()
        if (rootToTop().any { it.key == before }) while (currentRecord?.key != before && backward()) Unit
    }

    private fun hideSide() {
        // Screens opened from the side page, swiped back from or not, go with it.
        side?.dropAboveRoot()
        sideShowing = false
    }

    override fun snapshot(): NavStackList<NavStack.Record>? {
        val row = side?.rootToTop().orEmpty() + main.rootToTop()
        val current = currentRecord ?: return null
        val index = row.indexOfFirst { it.key == current.key }
        return navStackListOf(forwardItems = row.drop(index + 1), activeItem = current, backwardItems = row.take(index).asReversed())
    }

    override fun isRecordReachable(key: String, depth: Int, includeSaved: Boolean): Boolean {
        if (depth < 0) return false
        val row = snapshot()?.toList().orEmpty()
        val current = row.indexOfFirst { it.key == currentRecord?.key }
        val near = row.subList((current - depth).coerceAtLeast(0), (current + depth + 1).coerceAtMost(row.size))
        return near.any { it.key == key }
    }

    override fun containsRecord(record: NavStack.Record, includeSaved: Boolean): Boolean =
        snapshot()?.any { it.key == record.key } == true

    // Saved stacks are Circuit's way to swap one stack between roots; here every tab has a stack of its own.
    override fun saveState() = Unit
    override fun restoreState(screen: Screen): Boolean = false
    override fun peekState(): List<Screen> = emptyList()
    override fun removeState(screen: Screen): Boolean = false
}

private fun NavStack.Record.opensBeside(detail: PaneDetailScreen): Boolean = (screen as? PaneListScreen)?.opensBeside?.contains(detail.paneContent) == true

/** Every record, forward ones included, root first. */
private fun NavStack<out NavStack.Record>.rootToTop(): List<NavStack.Record> = snapshot()?.toList().orEmpty().asReversed()

private fun NavStack<out NavStack.Record>.dropAboveRoot() {
    while (forward()) Unit
    while (!isAtRoot) pop()
}
