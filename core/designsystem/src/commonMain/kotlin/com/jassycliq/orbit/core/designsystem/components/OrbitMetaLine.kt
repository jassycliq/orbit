package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jassycliq.orbit.core.designsystem.theme.Dimens

/** What an [OrbitMetaLine] shows, in order. An item that emits nothing takes no room and gets no dot. */
interface MetaLineScope {
    /**
     * One detail, laid out whole. [flexible]: it may be cut short ("compose_f…") when that saves a line, for a name whose
     * text ellipsizes. [dot] false: it belongs to the item before it (a flair, a saved star), so no dot between them.
     */
    fun item(flexible: Boolean = false, dot: Boolean = true, content: @Composable () -> Unit)
}

/**
 * A row's details with dots between them ("r/pics · ana · 6h · 98%"), laid out from the width it gets: a phone, a
 * two-pane list and a 200% font size all give it a different one. Whole items move to the next line when they don't fit;
 * nothing breaks inside an item, and a line never starts or ends with a dot. Text in an item is an
 * [OrbitMetaText] or like it: one line, with an ellipsis for a name longer than the whole line.
 *
 * Its minimum intrinsic width is the narrowest that keeps everything on one line (see [OrbitAdaptiveRow]).
 */
@Composable
fun OrbitMetaLine(modifier: Modifier = Modifier, spacing: Dp = Dimens.space4, content: MetaLineScope.() -> Unit) {
    val items = MetaItems().apply(content).items
    val dots = remember { MetaDots() }
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Layout(
        contents = items.map { it.content },
        modifier = modifier.drawBehind {
            dots.centers.forEach { drawCircle(color, DotSize.toPx() * fontScale / 2, if (layoutDirection == LayoutDirection.Rtl) it.copy(x = size.width - it.x) else it) }
        },
        measurePolicy = MetaLinePolicy(items, spacing, dots),
    )
}

/** The text of a detail in an [OrbitMetaLine]: one line, cut with an ellipsis. */
@Composable
fun OrbitMetaText(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, modifier, color = color, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

private class MetaItem(val flexible: Boolean, val dot: Boolean, val content: @Composable () -> Unit)

private class MetaItems : MetaLineScope {
    val items = mutableListOf<MetaItem>()

    override fun item(flexible: Boolean, dot: Boolean, content: @Composable () -> Unit) {
        items += MetaItem(flexible, dot, content)
    }
}

/** Where the dots go: known once the line is laid out, read when it draws. */
private class MetaDots {
    var centers by mutableStateOf(emptyList<Offset>())
}

private val DotSize = 1.5.dp

/** How short a flexible item may be cut: enough of a name to tell who it is. */
private val FlexibleMinWidth = 44.sp

private class MetaLinePolicy(private val items: List<MetaItem>, private val spacing: Dp, private val dots: MetaDots) : MultiContentMeasurePolicy {
    override fun MeasureScope.measure(measurables: List<List<Measurable>>, constraints: Constraints): MeasureResult {
        val shown = shown(measurables)
        val loose = Constraints(maxWidth = constraints.maxWidth)
        // Only a flexible item needs its width before it's measured; the others are as wide as they are.
        val placeables = arrayOfNulls<Placeable>(shown.size)
        val widths = IntArray(shown.size) { i ->
            val (item, measurable) = shown[i]
            if (item.flexible) measurable.maxIntrinsicWidth(Constraints.Infinity) else measurable.measure(loose).also { placeables[i] = it }.width
        }
        val fitted = fit(shown, widths, constraints.maxWidth)
        val placed = placeables.mapIndexed { i, it -> it ?: shown[i].second.measure(Constraints(maxWidth = fitted.widths[i])) }

        val gaps = gaps(shown)
        val at = arrayOfNulls<Offset>(placed.size)
        val centers = mutableListOf<Offset>()
        var width = 0
        var y = 0
        fitted.lines.forEach { line ->
            val height = line.maxOf { placed[it].height }
            var x = 0
            line.forEach { i ->
                if (i != line.first) {
                    if (shown[i].first.dot) centers += Offset(x + gaps[i] / 2f, y + height / 2f)
                    x += gaps[i]
                }
                at[i] = Offset(x.toFloat(), (y + (height - placed[i].height) / 2).toFloat())
                x += placed[i].width
            }
            width = maxOf(width, x)
            y += height
        }
        return layout(constraints.constrainWidth(width), constraints.constrainHeight(y)) {
            if (dots.centers != centers) dots.centers = centers
            placed.forEachIndexed { i, it -> at[i]?.let { offset -> it.placeRelative(offset.x.toInt(), offset.y.toInt()) } }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<List<IntrinsicMeasurable>>, height: Int): Int {
        val floor = FlexibleMinWidth.roundToPx()
        return oneLine(measurables) { item, width -> if (item.flexible) minOf(width, floor) else width }
    }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<List<IntrinsicMeasurable>>, height: Int): Int = oneLine(measurables) { _, width -> width }

    // A comment sits in a row sized by its intrinsic height. The default ones measure with stand-ins as wide as the line,
    // which would count a line per item.
    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<List<IntrinsicMeasurable>>, width: Int): Int = heightAt(measurables, width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<List<IntrinsicMeasurable>>, width: Int): Int = heightAt(measurables, width)

    private fun Density.heightAt(measurables: List<List<IntrinsicMeasurable>>, maxWidth: Int): Int {
        val shown = shown(measurables)
        val fitted = fit(shown, IntArray(shown.size) { shown[it].second.maxIntrinsicWidth(Constraints.Infinity) }, maxWidth)
        return fitted.lines.sumOf { line -> line.maxOf { shown[it].second.minIntrinsicHeight(fitted.widths[it]) } }
    }

    private fun Density.fit(shown: List<Pair<MetaItem, *>>, widths: IntArray, maxWidth: Int): MetaLines {
        val floor = FlexibleMinWidth.roundToPx()
        return fitMetaLines(widths, IntArray(widths.size) { if (shown[it].first.flexible) minOf(widths[it], floor) else widths[it] }, gaps(shown), maxWidth)
    }

    private inline fun Density.oneLine(measurables: List<List<IntrinsicMeasurable>>, widthOf: (MetaItem, Int) -> Int): Int {
        val shown = shown(measurables)
        return shown.sumOf { (item, measurable) -> widthOf(item, measurable.maxIntrinsicWidth(Constraints.Infinity)) } + gaps(shown).drop(1).sum()
    }

    private fun <T> shown(measurables: List<List<T>>): List<Pair<MetaItem, T>> = items.zip(measurables).mapNotNull { (item, emitted) -> emitted.firstOrNull()?.let { item to it } }

    /** The room before each item: around a dot, or half of that without one. It grows with the text. */
    private fun Density.gaps(shown: List<Pair<MetaItem, *>>): IntArray =
        IntArray(shown.size) { ((if (shown[it].first.dot) spacing * 2 + DotSize else spacing) * fontScale).roundToPx() }
}

/** [lines] of item indices, and how wide each item is on its line. */
internal class MetaLines(val lines: List<IntRange>, val widths: IntArray)

/**
 * Breaks items of [widths] into lines of [maxWidth], [gaps]`[i]` being the room before item i when it isn't first on its line.
 * Items keep their full width unless cutting some down to [minWidths] saves a line.
 */
internal fun fitMetaLines(widths: IntArray, minWidths: IntArray, gaps: IntArray, maxWidth: Int): MetaLines {
    val whole = breakLines(widths, gaps, maxWidth)
    val tight = breakLines(minWidths, gaps, maxWidth)
    if (whole.size <= tight.size) return MetaLines(whole, IntArray(widths.size) { minOf(widths[it], maxWidth) })
    val fitted = minWidths.copyOf()
    tight.forEach { line ->
        var spare = maxWidth.toLong() - line.sumOf { fitted[it].toLong() + if (it == line.first) 0 else gaps[it] }
        line.forEach { i ->
            val more = minOf(spare, (widths[i] - fitted[i]).toLong()).coerceAtLeast(0).toInt()
            fitted[i] += more
            spare -= more
        }
    }
    return MetaLines(tight, IntArray(fitted.size) { minOf(fitted[it], maxWidth) })
}

private fun breakLines(widths: IntArray, gaps: IntArray, maxWidth: Int): List<IntRange> = buildList {
    var start = 0
    var used = 0L
    widths.forEachIndexed { i, width ->
        val withThis = used + gaps[i] + width
        if (i > start && withThis > maxWidth) {
            add(start until i)
            start = i
            used = width.toLong()
        } else {
            used = if (i == start) width.toLong() else withThis
        }
    }
    if (widths.isNotEmpty()) add(start..widths.lastIndex)
}

/**
 * [content] with [actions] at the end of the row, or below it when [content] would have to be squeezed (its minimum intrinsic width
 * doesn't fit beside them).
 */
@Composable
fun OrbitAdaptiveRow(actions: @Composable () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(contents = listOf(content, actions), modifier = modifier) { (main, end), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val buttons = end.map { it.measure(loose) }
        val taken = buttons.sumOf { it.width }
        val beside = main.sumOf { it.minIntrinsicWidth(Constraints.Infinity) } + taken <= constraints.maxWidth
        val body = main.map { it.measure(if (beside) loose.copy(maxWidth = constraints.maxWidth - taken) else loose) }
        val bodyHeight = body.maxOfOrNull { it.height } ?: 0
        val buttonsHeight = buttons.maxOfOrNull { it.height } ?: 0
        val height = if (beside) maxOf(bodyHeight, buttonsHeight) else bodyHeight + buttonsHeight
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else body.sumOf { it.width } + taken
        layout(width, constraints.constrainHeight(height)) {
            body.forEach { it.placeRelative(0, if (beside) (height - it.height) / 2 else 0) }
            var x = width - taken
            buttons.forEach {
                it.placeRelative(x, if (beside) (height - it.height) / 2 else bodyHeight + (buttonsHeight - it.height) / 2)
                x += it.width
            }
        }
    }
}
