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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * One connected control for picking one of a few options (post kind, write/preview, settings choices).
 * The segments meet: only the two outer ends are rounded, and each separator is a small squiggle instead
 * of a straight line. The selected fill has squiggly edges too. On a tap the fill stretches over to the new
 * segment (its leading edge first, the trailing edge catching up) while the squiggles ripple and settle.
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
    ChoiceGroup(options, selected, label, onSelect, modifier, enabled, fillWidth, ChoiceSeparator.AnimatedSquiggle)
}

/** How segments are separated. Only [AnimatedSquiggle] ships; the others exist for comparison renders. */
internal enum class ChoiceSeparator { Straight, Squiggle, AnimatedSquiggle }

@Composable
internal fun <T> ChoiceGroup(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    fillWidth: Boolean,
    separator: ChoiceSeparator,
) {
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val indicator = remember(options.size) { ChoiceIndicator(options.size) }
    val animated = separator == ChoiceSeparator.AnimatedSquiggle
    val leadSpec = OrbitMotion.fastSpatial<Float>()
    val trailSpec = OrbitMotion.slowSpatial<Float>()
    val wiggleSpec = OrbitMotion.defaultSpatial<Float>()
    LaunchedEffect(indicator, selectedIndex, indicator.measured, animated) {
        if (indicator.measured) indicator.moveTo(selectedIndex, animated, leadSpec, trailSpec, wiggleSpec)
    }
    val colors = MaterialTheme.colorScheme
    val wave = if (separator == ChoiceSeparator.Straight) 0f else 1f
    Row(
        (if (fillWidth) modifier.fillMaxWidth() else modifier)
            .height(IntrinsicSize.Min)
            .alpha(if (enabled) 1f else DisabledAlpha)
            .clip(CircleShape)
            .background(colors.surfaceContainerHigh)
            .drawBehind {
                if (!indicator.measured) return@drawBehind
                drawSeparators(indicator, wave, colors.outline)
                drawFill(indicator, wave, colors.primary)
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

/** Where the selected fill is (its two edges, animated separately) and how lively its squiggles are. */
@Stable
private class ChoiceIndicator(count: Int) {
    private val starts = mutableStateListOf(*Array(count) { -1f })
    private val widths = mutableStateListOf(*Array(count) { 0f })
    val left = Animatable(0f)
    val right = Animatable(0f)
    val phase = Animatable(0f)
    val swing = Animatable(1f)
    private var placedOnce = false

    val measured: Boolean get() = widths.isNotEmpty() && widths.all { it > 0f }
    val total: Float get() = starts.last() + widths.last()
    val seams: List<Float> get() = starts.drop(1)

    fun place(index: Int, x: Float, width: Float) {
        starts[index] = x
        widths[index] = width
    }

    suspend fun moveTo(
        index: Int,
        animated: Boolean,
        lead: AnimationSpec<Float>,
        trail: AnimationSpec<Float>,
        wiggle: AnimationSpec<Float>,
    ) = coroutineScope {
        val newLeft = starts[index]
        val newRight = starts[index] + widths[index]
        if (!animated || !placedOnce) {
            placedOnce = true
            left.snapTo(newLeft)
            right.snapTo(newRight)
            return@coroutineScope
        }
        val goingRight = newLeft > left.value
        launch { (if (goingRight) right else left).animateTo(if (goingRight) newRight else newLeft, lead) }
        launch { (if (goingRight) left else right).animateTo(if (goingRight) newLeft else newRight, trail) }
        launch { phase.animateTo(phase.value + (if (goingRight) 1f else -1f), wiggle) }
        launch {
            swing.snapTo(WiggleSwing)
            swing.animateTo(1f, wiggle)
        }
    }

    /** How much of segment [index] the fill covers (0..1), which tints its label. */
    fun coverage(index: Int, selected: Boolean): Float {
        if (!measured || widths[index] <= 0f) return if (selected) 1f else 0f
        val start = starts[index]
        val end = start + widths[index]
        return ((min(end, right.value) - max(start, left.value)) / widths[index]).coerceIn(0f, 1f)
    }
}

/** A tap makes the squiggles swing this much wider, then they settle back. */
private const val WiggleSwing = 1.8f

/** Waves per separator: a couple of gentle curves over the full height, not a zigzag. */
private const val SquiggleWaves = 2

/** Horizontal position of a squiggly edge at height [y], swinging around [centerX]. */
private fun DrawScope.squiggleX(centerX: Float, y: Float, amplitude: Float, phase: Float): Float =
    centerX + amplitude * sin(2 * PI * (SquiggleWaves * y / size.height + phase)).toFloat()

/** The selected fill: full height, its inner edges following the same squiggle as the separators. */
private fun DrawScope.drawFill(indicator: ChoiceIndicator, wave: Float, color: Color) {
    val amplitude = Dimens.squiggleAmplitude.toPx() * wave * indicator.swing.value
    val phase = indicator.phase.value
    val total = indicator.total
    // Springs overshoot; keep the fill inside the pill.
    val left = indicator.left.value.coerceIn(0f, total)
    val right = indicator.right.value.coerceIn(0f, total)
    // Flatten an edge as it reaches a rounded end so the wave doesn't bite into the pill.
    val easeIn = 4 * Dimens.squiggleAmplitude.toPx()
    val leftAmp = amplitude * (left / easeIn).coerceIn(0f, 1f)
    val rightAmp = amplitude * ((total - right) / easeIn).coerceIn(0f, 1f)
    val step = density
    val path = Path().apply {
        moveTo(squiggleX(left, 0f, leftAmp, phase), 0f)
        lineTo(squiggleX(right, 0f, rightAmp, phase), 0f)
        var y = 0f
        while (y < size.height) {
            y = (y + step).coerceAtMost(size.height)
            lineTo(squiggleX(right, y, rightAmp, phase), y)
        }
        lineTo(squiggleX(left, y, leftAmp, phase), y)
        while (y > 0f) {
            y = (y - step).coerceAtLeast(0f)
            lineTo(squiggleX(left, y, leftAmp, phase), y)
        }
        close()
    }
    drawPath(path, color)
}

/** A squiggle down the full height of each seam, fading out where the fill reaches it. */
private fun DrawScope.drawSeparators(indicator: ChoiceIndicator, wave: Float, color: Color) {
    val amplitude = Dimens.squiggleAmplitude.toPx() * wave * indicator.swing.value
    val phase = indicator.phase.value
    val inset = Dimens.squiggleStroke.toPx() / 2
    val fade = Dimens.space8.toPx()
    val step = density
    val stroke = Stroke(width = Dimens.squiggleStroke.toPx(), cap = StrokeCap.Round)
    indicator.seams.forEach { seam ->
        val outside = max(indicator.left.value - seam, seam - indicator.right.value)
        val alpha = (outside / fade).coerceIn(0f, 1f)
        if (alpha <= 0f) return@forEach
        val path = Path().apply {
            var y = inset
            moveTo(squiggleX(seam, y, amplitude, phase), y)
            while (y < size.height - inset) {
                y = (y + step).coerceAtMost(size.height - inset)
                lineTo(squiggleX(seam, y, amplitude, phase), y)
            }
        }
        drawPath(path, color, alpha = alpha, style = stroke)
    }
}
