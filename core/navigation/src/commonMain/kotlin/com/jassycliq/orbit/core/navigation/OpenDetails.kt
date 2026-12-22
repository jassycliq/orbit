package com.jassycliq.orbit.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.screen.Screen

/** The detail a list has open in the pane beside it ([rememberOpenDetail]). */
@Stable
class OpenDetail internal constructor(screen: Screen? = null, carried: CarriedState = CarriedState()) {
    private var open by mutableStateOf(screen to carried)

    /** What's open, or null. */
    var screen: Screen?
        get() = open.first
        set(value) {
            if (value != open.first) open = value to CarriedState()
        }

    /** What [screen] takes along when it becomes a page of its own. */
    val carried: CarriedState get() = open.second

    /** Whether the window has room for a detail beside the list ([LocalDetailsBeside]). */
    internal var besideList = false

    /**
     * Opens [screen] where this window shows details: beside the list, or as a page of [navigator] where there's no room.
     * Everything in a list that opens an item goes through here (a tap, its thumbnail, a swipe, a key), so they all agree.
     */
    fun open(screen: PaneDetailScreen, navigator: Navigator) {
        if (besideList) this.screen = screen.opened(inPane = true) else navigator.goTo(screen.opened(inPane = false))
    }

    /** Opens [screen] with what it already had loaded as a page. */
    internal fun adopt(screen: Screen, carried: CarriedState) {
        open = screen to carried
    }

    internal companion object {
        val Saver: Saver<OpenDetail, Any> = listSaver(save = { listOf(it.screen) }, restore = { OpenDetail(it.firstOrNull()) })
    }
}

/** The [OpenDetail] of the list showing here, provided by the tab shell. */
val LocalOpenDetail = compositionLocalOf<OpenDetail?> { null }

/** Whether lists show what they open beside them here, provided along with the window's size. */
val LocalDetailsBeside = compositionLocalOf { false }

/**
 * Which detail this list has open beside it. A [PaneListScreen]'s presenter keeps its selection here rather than in
 * state of its own, so the tab shell can move the open detail in and out of the pane as the window changes.
 */
@Composable
fun rememberOpenDetail(): OpenDetail {
    val detail = LocalOpenDetail.current ?: rememberSaveable(saver = OpenDetail.Saver) { OpenDetail() }
    val besideList = LocalDetailsBeside.current
    SideEffect { detail.besideList = besideList }
    return detail
}

/** Every open detail of the tab shell: the ones beside a list and the ones on a page, by the key of their record. */
@Stable
class OpenDetails {
    private val beside = mutableMapOf<String, OpenDetail>()
    private val pages = mutableMapOf<String, CarriedState>()

    /** What the list on record [key] has open beside it. */
    fun beside(key: String): OpenDetail = beside.getOrPut(key) { OpenDetail() }

    /** What the page on record [key] takes along when it moves beside its list. */
    fun page(key: String): CarriedState = pages.getOrPut(key) { CarriedState() }

    /** The page on record [page] now shows beside the list on record [list], as [screen]. */
    fun moveBeside(page: String, list: String, screen: Screen) {
        beside(list).adopt(screen, page(page))
        pages -= page
    }

    /** What was beside the list on record [list] is now the page on record [page]. */
    fun moveToPage(list: String, page: String) {
        val detail = beside(list)
        pages[page] = detail.carried
        detail.screen = null
    }

    /** Forgets what belonged to records that are gone. */
    fun keepOnly(records: Set<String>) {
        beside.keys.retainAll(records)
        pages.keys.retainAll(records)
    }

    /** Closes the details that belong to the account being left. */
    fun leaveAccount() {
        beside.values.forEach { if (it.screen !is AccountFreeScreen) it.screen = null }
    }

    internal fun save(): List<Any> = beside.flatMap { (key, detail) -> detail.screen?.let { listOf(key, it) }.orEmpty() }

    internal fun restore(saved: List<Any>) {
        if (beside.isEmpty()) saved.chunked(2) { (key, screen) -> beside[key as String] = OpenDetail(screen as Screen) }
    }
}

/** The tab shell's [OpenDetails]: retained while another screen covers it, and what's open saved with the app's state. */
@Composable
fun rememberOpenDetails(): OpenDetails {
    val details = rememberRetained { OpenDetails() }
    return rememberSaveable(saver = listSaver<OpenDetails, Any>(save = { it.save() }, restore = { saved -> details.apply { restore(saved) } })) { details }
}
