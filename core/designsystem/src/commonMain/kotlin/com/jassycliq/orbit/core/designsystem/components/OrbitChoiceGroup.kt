package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/**
 * One connected control for picking one of a few options (post kind, write/preview, settings choices).
 * The segments meet: only the two outer ends are rounded, and each separator is one soft S down the full
 * height instead of a straight line. The selected fill's inner edges follow the same curve. On a tap the
 * fill stretches over to the new segment (its leading edge first, the trailing edge catching up) while the
 * curves ripple and settle.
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
    val indicator = remember(options.size) { SlidingIndicator(options.size) }
    val leadSpec = OrbitMotion.fastSpatial<Float>()
    val trailSpec = OrbitMotion.defaultSpatial<Float>()
    val wiggleSpec = OrbitMotion.fastSpatial<Float>()
    LaunchedEffect(indicator, selectedIndex, indicator.measured) {
        if (indicator.measured) indicator.moveTo(selectedIndex, leadSpec, trailSpec, wiggleSpec)
    }
    ChoiceSegments(
        options = options,
        selectedIndex = selectedIndex,
        indicator = indicator,
        label = label,
        onSelect = onSelect,
        enabled = enabled,
        fillWidth = fillWidth,
        modifier = if (fillWidth) modifier.fillMaxWidth() else modifier,
    )
}

/**
 * [OrbitChoiceGroup] for more options than fit across the screen (inbox boxes): the same connected control,
 * scrolling sideways, with the selected segment scrolled toward the middle. It's switched often, so the fill
 * only stretches; the separators stay still.
 */
@Composable
fun <T> OrbitScrollingChoiceGroup(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: Dp = Dimens.pagePadding,
) {
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val indicator = remember(options.size) { SlidingIndicator(options.size) }
    val scroll = rememberScrollState()
    val leadSpec = OrbitMotion.fastSpatial<Float>()
    val trailSpec = OrbitMotion.defaultSpatial<Float>()
    val scrollSpec = OrbitMotion.defaultSpatial<Float>()
    val padding = with(LocalDensity.current) { contentPadding.toPx() }
    LaunchedEffect(indicator, selectedIndex, indicator.measured) {
        if (!indicator.measured) return@LaunchedEffect
        val animate = indicator.total > 0f && indicator.left.value != indicator.right.value
        launch { indicator.reveal(selectedIndex, scroll, padding, scrollSpec, animate) }
        indicator.moveTo(selectedIndex, leadSpec, trailSpec)
    }
    ChoiceSegments(
        options = options,
        selectedIndex = selectedIndex,
        indicator = indicator,
        label = label,
        onSelect = onSelect,
        enabled = true,
        fillWidth = false,
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scroll)
            .padding(horizontal = contentPadding),
    )
}

/** The connected row itself: pill background, separators and fill drawn behind the segments. */
@Composable
private fun <T> ChoiceSegments(
    options: List<T>,
    selectedIndex: Int,
    indicator: SlidingIndicator,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    enabled: Boolean,
    fillWidth: Boolean,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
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

internal const val DisabledAlpha = 0.38f

/** Waves per separator: one soft S over the full height, not a zigzag. */
private const val SquiggleWaves = 1

/** Horizontal position of a squiggly edge at height [y], swinging around [centerX]. */
private fun DrawScope.squiggleX(centerX: Float, y: Float, amplitude: Float, phase: Float): Float =
    centerX + amplitude * sin(2 * PI * (SquiggleWaves * y / size.height + phase)).toFloat()

/** The selected fill: full height, its inner edges following the same squiggle as the separators. */
private fun DrawScope.drawFill(indicator: SlidingIndicator, color: Color) {
    val amplitude = Dimens.squiggleAmplitude.toPx() * indicator.swing.value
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
private fun DrawScope.drawSeparators(indicator: SlidingIndicator, color: Color) {
    val amplitude = Dimens.squiggleAmplitude.toPx() * indicator.swing.value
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
