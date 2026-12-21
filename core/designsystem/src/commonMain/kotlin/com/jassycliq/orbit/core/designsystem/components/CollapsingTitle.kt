package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.util.lerp
import kotlin.math.ceil

/**
 * A large top bar's title as one element that travels between the bar's two rows while it collapses,
 * like a shared element driven by the scroll: the big title shrinks and slides up into the toolbar row
 * (and back) instead of fading out while a second, small copy fades in.
 *
 * Material lays out a title in each row. Both keep their place, semantics and touch targets; only their
 * drawing changes. At rest (fully expanded or collapsed) the real titles draw as Material draws them, so
 * text, and any shared element flying into a title from another screen, looks exactly as before. Between
 * the two, they stop drawing and the bar draws a single copy: the expanded text, laid out once and scaled
 * down as it moves (like a shared element's scale-to-bounds), so the glyphs glide instead of stepping. A title that wraps to two lines when expanded can't travel as one line, so it keeps the crossfade.
 */
@Stable
internal class CollapsingTitle(private val barState: TopAppBarState) {
    val title = Slot()
    val subtitle = Slot()

    /** The title's ▾ when the title opens something (the feed's Jump Bar). */
    val icon = Slot()

    var bar: LayoutCoordinates? = null
    var expandedTitleLines by mutableIntStateOf(1)

    val fraction: Float get() = barState.collapsedFraction

    /** True while the bar is between its rest states and draws the travelling copy. */
    val travelling: Boolean
        get() = expandedTitleLines <= 1 && fraction.let { it > 0f && it < 1f }

    /** Where a piece of the expanded row sits once the bar is back at rest (the row moves up as it shrinks). */
    fun expandedAtRest(position: Offset): Offset = position.copy(y = position.y - barState.heightOffset)

    /** One piece of the title (text or icon), as laid out in the expanded and the collapsed row. */
    @Stable
    class Slot {
        var expanded: LayoutCoordinates? = null
        var collapsed: LayoutCoordinates? = null
        var expandedStyle by mutableStateOf<TextStyle?>(null)
        var collapsedStyle by mutableStateOf<TextStyle?>(null)

        fun modifier(expandedRow: Boolean): Modifier =
            Modifier.onPlaced { if (expandedRow) expanded = it else collapsed = it }

        fun style(expandedRow: Boolean, style: TextStyle) {
            if (expandedRow) expandedStyle = style else collapsedStyle = style
        }
    }
}

/** A slot's real content, hidden while [title] draws its travelling copy. */
internal fun Modifier.hiddenWhileTravelling(title: CollapsingTitle): Modifier =
    drawWithContent { if (!title.travelling) drawContent() }

/** Draws [title]'s travelling copy over the bar this modifier sits on (clipped to it). */
@Composable
internal fun Modifier.collapsingTitle(
    title: CollapsingTitle,
    titleText: String,
    subtitleText: String?,
    icon: Painter?,
): Modifier {
    val measurer = rememberTextMeasurer(cacheSize = 8)
    return onPlaced { title.bar = it }.drawWithContent {
        drawContent()
        if (!title.travelling) return@drawWithContent
        val bar = title.bar?.takeIf { it.isAttached } ?: return@drawWithContent
        val fraction = title.fraction
        clipRect {
            drawTravellingText(measurer, bar, title, title.title, titleText, fraction)
            if (subtitleText != null) drawTravellingText(measurer, bar, title, title.subtitle, subtitleText, fraction)
            if (icon != null) drawTravellingIcon(bar, title, icon, fraction)
        }
    }
}

private fun DrawScope.drawTravellingText(
    measurer: TextMeasurer,
    bar: LayoutCoordinates,
    title: CollapsingTitle,
    slot: CollapsingTitle.Slot,
    text: String,
    fraction: Float,
) {
    val (start, end) = slot.positions(bar, title) ?: return
    val startStyle = slot.expandedStyle ?: return
    val endStyle = slot.collapsedStyle ?: return
    val startWidth = slot.expanded?.size?.width ?: return
    val endWidth = slot.collapsed?.size?.width ?: return
    // The text is laid out once, at its expanded size, and that one layout is scaled down: laying it out again at
    // each in-between font size moves every glyph to new whole-pixel positions each frame, which reads as
    // stepping. The theme's styles use TextMotion.Animated, so the scaled glyphs keep sub-pixel positions.
    val small = measurer.measure(text, endStyle, maxLines = 1)
    val scale = lerp(1f, fontScale(startStyle, endStyle), fraction)
    // A title that fits its row at each size travels at its natural width. One that the toolbar ellipsizes
    // narrows from its expanded width to that ellipsized width on the way. The slack covers the few pixels by
    // which glyph widths at one size differ from the other size's the rows were measured with.
    val natural = measurer.measure(text, startStyle, maxLines = 1)
    val room = lerp(startWidth.toFloat(), endWidth.toFloat(), fraction)
    val fits = natural.size.width * scale <= room * WidthSlack + 2f
    val layout = if (fits) {
        natural
    } else {
        measurer.measure(
            text = text,
            style = startStyle,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            constraints = Constraints(maxWidth = ceil(room / scale).toInt() + 1),
        )
    }
    // Baselines travel from one row's to the other's, so the hand-off at either end lands on the real title.
    val baseline = lerp(start.y + layout.firstBaseline, end.y + small.firstBaseline, fraction)
    translate(lerp(start.x, end.x, fraction), baseline) {
        scale(scale, scale, pivot = Offset.Zero) {
            drawText(layout, color = lerp(startStyle.color, endStyle.color, fraction), topLeft = Offset(0f, -layout.firstBaseline))
        }
    }
}

private const val WidthSlack = 1.03f

/** How much smaller the collapsed style's text is than the expanded style's. */
private fun fontScale(expanded: TextStyle, collapsed: TextStyle): Float {
    val from = expanded.fontSize
    val to = collapsed.fontSize
    return if (from.isSp && to.isSp && from.value > 0f) to.value / from.value else 1f
}

private fun DrawScope.drawTravellingIcon(bar: LayoutCoordinates, title: CollapsingTitle, icon: Painter, fraction: Float) {
    val (start, end) = title.icon.positions(bar, title) ?: return
    val size = title.icon.collapsed?.size ?: return
    val color = title.title.collapsedStyle?.color ?: return
    val topLeft = lerp(start, end, fraction)
    translate(topLeft.x, topLeft.y) {
        with(icon) { draw(Size(size.width.toFloat(), size.height.toFloat()), colorFilter = ColorFilter.tint(color)) }
    }
}

/** This piece's expanded (at rest) and collapsed positions in [bar]'s coordinates. */
private fun CollapsingTitle.Slot.positions(bar: LayoutCoordinates, title: CollapsingTitle): Pair<Offset, Offset>? {
    val expanded = expanded?.takeIf { it.isAttached } ?: return null
    val collapsed = collapsed?.takeIf { it.isAttached } ?: return null
    return title.expandedAtRest(bar.localPositionOf(expanded, Offset.Zero)) to bar.localPositionOf(collapsed, Offset.Zero)
}

@Composable
internal fun rememberCollapsingTitle(state: TopAppBarState): CollapsingTitle = remember(state) { CollapsingTitle(state) }
