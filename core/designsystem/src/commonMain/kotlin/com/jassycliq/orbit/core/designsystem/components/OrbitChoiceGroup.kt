package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

/**
 * One connected control for picking one of a few options (post kind, write/preview, settings choices).
 * The segments meet: only the two outer ends are rounded, with a full-height line between segments. On a
 * tap the selected fill stretches over to the new segment (its leading edge first, the trailing edge
 * catching up) and each label changes color as the fill passes under it.
 */
@Composable
fun <T> OrbitChoiceGroup(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fillWidth: Boolean = true,
) {
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val indicator = remember(options.size) { ChoiceIndicator(options.size) }
    val leadSpec = OrbitMotion.fastSpatial<Float>()
    val trailSpec = OrbitMotion.slowSpatial<Float>()
    LaunchedEffect(indicator, selectedIndex, indicator.measured) {
        if (indicator.measured) indicator.moveTo(selectedIndex, leadSpec, trailSpec)
    }
    val colors = MaterialTheme.colorScheme
    Row(
        (if (fillWidth) modifier.fillMaxWidth() else modifier)
            .height(IntrinsicSize.Min)
            .alpha(if (enabled) 1f else DisabledAlpha)
            .clip(CircleShape)
            .background(colors.surfaceContainerHigh)
            .drawBehind {
                if (!indicator.measured) return@drawBehind
                drawSeparators(indicator, colors.outline)
                drawFill(indicator, colors.primary)
            }
            .selectableGroup(),
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = index == selectedIndex
            Box(
                contentAlignment = Alignment.Center,
                modifier = (if (fillWidth) Modifier.weight(1f) else Modifier)
                    .fillMaxHeight()
                    .heightIn(min = Dimens.touchTarget)
                    .onPlaced { indicator.place(index, it.positionInParent().x, it.size.width.toFloat()) }
                    .semantics { this.selected = isSelected }
                    .throttledClickable(enabled = enabled, role = Role.RadioButton, onClick = { onSelect(option) })
                    .padding(horizontal = Dimens.space16),
            ) {
                Text(
                    label(option),
                    color = lerp(colors.onSurface, colors.onPrimary, indicator.coverage(index, isSelected)),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private const val DisabledAlpha = 0.38f

/** Where each segment sits and where the selected fill is (its two edges animate separately). */
@Stable
private class ChoiceIndicator(count: Int) {
    private val starts = mutableStateListOf(*Array(count) { -1f })
    private val widths = mutableStateListOf(*Array(count) { 0f })
    val left = Animatable(0f)
    val right = Animatable(0f)
    private var placedOnce = false

    val measured: Boolean get() = widths.isNotEmpty() && widths.all { it > 0f }
    val total: Float get() = starts.last() + widths.last()
    val seams: List<Float> get() = starts.drop(1)

    fun place(index: Int, x: Float, width: Float) {
        starts[index] = x
        widths[index] = width
    }

    suspend fun moveTo(index: Int, lead: AnimationSpec<Float>, trail: AnimationSpec<Float>) = coroutineScope {
        val newLeft = starts[index]
        val newRight = starts[index] + widths[index]
        if (!placedOnce) {
            placedOnce = true
            left.snapTo(newLeft)
            right.snapTo(newRight)
            return@coroutineScope
        }
        val goingRight = newLeft > left.value
        launch { (if (goingRight) right else left).animateTo(if (goingRight) newRight else newLeft, lead) }
        launch { (if (goingRight) left else right).animateTo(if (goingRight) newLeft else newRight, trail) }
    }

    /** How much of segment [index] the fill covers (0..1), which tints its label. */
    fun coverage(index: Int, selected: Boolean): Float {
        if (!measured) return if (selected) 1f else 0f
        val start = starts[index]
        val end = start + widths[index]
        return ((min(end, right.value) - max(start, left.value)) / widths[index]).coerceIn(0f, 1f)
    }
}

/** The selected fill, kept inside the pill when a spring overshoots. */
private fun DrawScope.drawFill(indicator: ChoiceIndicator, color: Color) {
    val left = indicator.left.value.coerceIn(0f, indicator.total)
    val right = indicator.right.value.coerceIn(0f, indicator.total)
    drawRect(color, topLeft = Offset(left, 0f), size = Size(right - left, size.height))
}

/** A full-height line at each seam, fading out as the fill reaches it. */
private fun DrawScope.drawSeparators(indicator: ChoiceIndicator, color: Color) {
    val fade = Dimens.space8.toPx()
    val width = Dimens.choiceSeparator.toPx()
    indicator.seams.forEach { seam ->
        val outside = max(indicator.left.value - seam, seam - indicator.right.value)
        val alpha = (outside / fade).coerceIn(0f, 1f)
        if (alpha > 0f) drawLine(color, Offset(seam, 0f), Offset(seam, size.height), strokeWidth = width, alpha = alpha)
    }
}
