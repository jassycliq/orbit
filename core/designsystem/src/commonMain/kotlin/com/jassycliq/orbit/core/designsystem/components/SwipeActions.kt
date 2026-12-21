package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.jassycliq.orbit.core.model.LongSwipeTrigger
import com.jassycliq.orbit.core.model.rubberBand
import kotlinx.coroutines.launch

/** Drag distance that arms the short action: 1.5 touch targets, reachable without re-gripping the phone. */
private val ShortSwipe = 72.dp

/** How far a row gives toward a side with no action before it stops: friction, not a wall. */
private val EdgeGive = 24.dp

private const val IDLE_ICON_SCALE = 0.9f
private const val ARMED_ICON_SCALE = 1.15f

/** The user's "Long Swipe Trigger Point", provided at the app root so every swipeable row follows it. */
val LocalLongSwipeTrigger = staticCompositionLocalOf { LongSwipeTrigger.Normal }

/**
 * Icon color on a swipe [fill]: the paired `on*` color for Orbit and Material fills, otherwise whichever
 * of black or white contrasts more (0.179 is the luminance where the two are equal).
 */
@Composable
private fun swipeContentColor(fill: Color): Color =
    OrbitColors.contentColorFor(fill)
        .takeOrElse { MaterialTheme.colorScheme.contentColorFor(fill) }
        .takeOrElse { if (fill.luminance() > 0.179f) Color.Black else Color.White }

/**
 * One slot of Apollo-style swipe actions. [color] fills the row behind the swipe; the icon takes the
 * matching `on*` color when [color] is one of [OrbitColors] or a Material scheme color.
 */
data class SwipeAction(val icon: ImageVector, val label: String, val color: Color, val onTrigger: () -> Unit)

/**
 * Apollo's four-slot swipe gesture: dragging the row reveals a colored background + icon. Releasing past
 * the short threshold fires the short action; past the long threshold ([LocalLongSwipeTrigger], capped so
 * tablets don't need a half-screen drag), the long action. Haptics tick when crossing each threshold.
 * [leading] slots trigger on a rightward drag (from the left edge).
 *
 * The same actions are exposed as accessibility custom actions, so TalkBack, Switch Access and keyboard
 * users reach them without the gesture.
 */
@Composable
fun SwipeActions(
    modifier: Modifier = Modifier,
    leadingShort: SwipeAction? = null,
    leadingLong: SwipeAction? = null,
    trailingShort: SwipeAction? = null,
    trailingLong: SwipeAction? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val shortPx = with(density) { ShortSwipe.toPx() }
    val widthPx = remember { floatArrayOf(1f) }
    val trigger = LocalLongSwipeTrigger.current
    val longPx = with(density) { trigger.distanceDp(widthPx[0] / density.density, ShortSwipe.value).dp.toPx() }
    val lastStage = remember { intArrayOf(0) }
    val edgeGivePx = with(density) { EdgeGive.toPx() }
    // Where the finger has actually dragged the row; the row shows it, or a resisted version toward a side
    // that has no action.
    val dragged = remember { floatArrayOf(0f) }

    val x = offset.value
    val stage = when {
        abs(x) >= longPx -> 2
        abs(x) >= shortPx -> 1
        else -> 0
    }
    val action = when {
        x > 0 && stage == 2 -> leadingLong ?: leadingShort
        x > 0 && stage == 1 -> leadingShort
        x < 0 && stage == 2 -> trailingLong ?: trailingShort
        x < 0 && stage == 1 -> trailingShort
        else -> null
    }
    val background by animateColorAsState(
        action?.color ?: MaterialTheme.colorScheme.surfaceContainerHighest,
        OrbitMotion.fastEffects(),
    )
    // The icon grows when an action is armed and shrinks back when it isn't, on the same spring as the fill.
    val iconScale by animateFloatAsState(if (stage > 0) ARMED_ICON_SCALE else IDLE_ICON_SCALE, OrbitMotion.fastSpatial())
    val settle = OrbitMotion.defaultSpatial<Float>()

    val swipeActions = listOfNotNull(leadingShort, leadingLong, trailingShort, trailingLong).distinctBy { it.label }
    Box(
        modifier
            .clipToBounds()
            .onSizeChanged { widthPx[0] = it.width.toFloat() }
            .semantics {
                if (enabled && swipeActions.isNotEmpty()) {
                    customActions = swipeActions.map { action ->
                        CustomAccessibilityAction(action.label) {
                            action.onTrigger()
                            true
                        }
                    }
                }
            },
    ) {
        Box(Modifier.matchParentSize().background(background)) {
            val icon = action ?: if (x > 0) leadingShort else trailingShort
            if (icon != null && x != 0f) {
                Icon(
                    imageVector = icon.icon,
                    contentDescription = icon.label,
                    tint = if (action != null) swipeContentColor(action.color) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(if (x > 0) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = Dimens.space24)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        },
                )
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .background(MaterialTheme.colorScheme.surface)
                .draggable(
                    enabled = enabled,
                    orientation = Orientation.Horizontal,
                    onDragStarted = { dragged[0] = offset.value },
                    state = rememberDraggableState { delta ->
                        dragged[0] += delta
                        val raw = dragged[0]
                        val allowed = (raw > 0 && leadingShort != null) || (raw < 0 && trailingShort != null)
                        val next = if (allowed) raw else rubberBand(raw, edgeGivePx)
                        scope.launch { offset.snapTo(next) }
                        val newStage = if (!allowed) 0 else when {
                            abs(next) >= longPx -> 2
                            abs(next) >= shortPx -> 1
                            else -> 0
                        }
                        if (newStage != lastStage[0]) {
                            if (newStage > 0) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            lastStage[0] = newStage
                        }
                    },
                    onDragStopped = { velocity ->
                        val fired = action
                        lastStage[0] = 0
                        dragged[0] = 0f
                        // The row keeps the finger's momentum as it settles back.
                        scope.launch { offset.animateTo(0f, settle, initialVelocity = velocity) }
                        fired?.onTrigger?.invoke()
                    },
                ),
            content = { content() },
        )
    }
}
