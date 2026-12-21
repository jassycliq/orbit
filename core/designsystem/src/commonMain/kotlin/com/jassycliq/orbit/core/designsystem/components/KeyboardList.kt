package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.jassycliq.orbit.core.designsystem.theme.jumpToItem
import com.jassycliq.orbit.core.keyboard.KeyCommand
import com.jassycliq.orbit.core.keyboard.KeyCommandHandler
import com.jassycliq.orbit.core.keyboard.ListCursor
import kotlin.math.min
import kotlinx.coroutines.launch

/**
 * The row a list's keyboard cursor is on (a [LazyListState] item index), or null before the first arrow press.
 * Saved with the screen, so it's still there after the media viewer or a pushed screen comes back.
 */
@Stable
class KeyboardListCursor internal constructor(private val saved: MutableState<Int?>) {
    var index: Int?
        get() = saved.value
        internal set(value) {
            saved.value = value
        }

    fun isAt(index: Int): Boolean = this.index == index
}

/** How much of the screen a page key scrolls, so a line of the last page stays in view. */
private const val PAGE_FRACTION = 0.85f

/**
 * Apollo's hardware-keyboard browsing for a screen's main list: ↓/↑ (J/K) move a cursor over [rows] and keep it
 * in view, Return opens the row ([onOpen]), M opens its media ([onOpenMedia], false when it has none), Page
 * Up/Down and Space page, Home/End jump to the ends. [onCommand] sees every command first, for the screen's own
 * shortcuts (refresh, Find in Comments). Works while the screen is on show; draw the cursor with
 * [keyboardCursor].
 */
@Composable
fun rememberKeyboardList(
    listState: LazyListState,
    rows: IntRange,
    onOpen: (Int) -> Unit,
    onOpenMedia: (Int) -> Boolean = { false },
    enabled: Boolean = true,
    onCommand: (KeyCommand) -> Boolean = { false },
): KeyboardListCursor {
    val saved = rememberSaveable { mutableStateOf<Int?>(null) }
    val cursor = remember(saved) { KeyboardListCursor(saved) }
    // Scrolling is UI animation, so the list's own scope runs it.
    val scope = rememberCoroutineScope()
    val spec = OrbitMotion.defaultSpatial<Float>()
    val currentRows by rememberUpdatedState(rows)
    val open by rememberUpdatedState(onOpen)
    val openMedia by rememberUpdatedState(onOpenMedia)
    val screenCommand by rememberUpdatedState(onCommand)
    fun visible(): IntRange {
        val items = listState.layoutInfo.visibleItemsInfo
        return if (items.isEmpty()) IntRange.EMPTY else items.first().index..items.last().index
    }
    fun move(forward: Boolean): Boolean {
        val next = ListCursor.step(cursor.index, currentRows, visible(), forward) ?: return false
        cursor.index = next
        scope.launch { listState.reveal(next, spec) }
        return true
    }
    fun page(forward: Boolean) {
        val info = listState.layoutInfo
        val height = (info.viewportEndOffset - info.viewportStartOffset) * PAGE_FRACTION
        scope.launch {
            listState.animateScrollBy(if (forward) height else -height, spec)
            cursor.index = ListCursor.keep(cursor.index, visible())
        }
    }
    KeyCommandHandler(enabled) { command ->
        if (screenCommand(command)) return@KeyCommandHandler true
        when (command) {
            KeyCommand.NextItem -> move(forward = true)
            KeyCommand.PreviousItem -> move(forward = false)
            KeyCommand.Open -> cursor.index?.takeIf { it in currentRows }?.let(open) != null
            KeyCommand.OpenMedia -> cursor.index?.takeIf { it in currentRows }?.let(openMedia) ?: false
            KeyCommand.PageDown -> true.also { page(forward = true) }
            KeyCommand.PageUp -> true.also { page(forward = false) }
            KeyCommand.ScrollToTop -> true.also {
                cursor.index = null
                scope.launch { listState.jumpToItem(0) }
            }
            KeyCommand.ScrollToBottom -> true.also {
                cursor.index = null
                scope.launch { listState.jumpToItem((listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)) }
            }
            else -> false
        }
    }
    return cursor
}

/** Scrolls just enough to show the whole item at [index] (its top, when it's taller than the screen). */
private suspend fun LazyListState.reveal(index: Int, spec: AnimationSpec<Float>) {
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return jumpToItem(index)
    val bottom = info.viewportEndOffset - info.afterContentPadding
    when {
        item.offset < 0 -> animateScrollBy(item.offset.toFloat(), spec)
        item.offset + item.size > bottom -> animateScrollBy(min(item.offset + item.size - bottom, item.offset).toFloat(), spec)
    }
}

/** Outlines the row the keyboard cursor is on (see [rememberKeyboardList]). */
@Composable
fun Modifier.keyboardCursor(active: Boolean): Modifier {
    if (!active) return this
    val color = MaterialTheme.colorScheme.primary
    return drawWithContent {
        drawContent()
        val width = Dimens.space2.toPx()
        drawRect(color, topLeft = Offset(width / 2, width / 2), size = Size(size.width - width, size.height - width), style = Stroke(width))
    }
}
