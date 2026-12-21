package com.jassycliq.orbit.core.designsystem.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import com.jassycliq.orbit.core.model.jumpSnapIndex

/** How far a pressed custom surface shrinks: enough to confirm the touch, not enough to look like a move. */
private const val PRESSED_SCALE = 0.95f

/** Small things appear from 90% of their size, never from zero (design/MOTION_AUDIT.md). */
private const val POP_FROM_SCALE = 0.9f

/** Inserted rows fade in one after another, this far apart, and only the first few wait. */
private const val STAGGER_STEP_MS = 40L
private const val STAGGER_MAX_STEPS = 4

/**
 * Swaps between whole states (loading, error, empty, content) with a fade only: no slide and no size change,
 * because it happens once per load and only has to avoid a hard cut. [contentKey] decides what counts as a
 * new state, so a list that just gains rows keeps its place instead of fading. [fast] is for small labels and
 * button content that change state on a tap.
 */
@Composable
fun <S> OrbitCrossfade(
    targetState: S,
    modifier: Modifier = Modifier,
    contentKey: (S) -> Any? = { it },
    contentAlignment: Alignment = Alignment.TopStart,
    fast: Boolean = false,
    content: @Composable (S) -> Unit,
) {
    val enter = if (fast) OrbitMotion.fastEffects<Float>() else OrbitMotion.defaultEffects()
    val exit = OrbitMotion.fastEffects<Float>()
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = { (fadeIn(enter) togetherWith fadeOut(exit)).using(null) },
        contentAlignment = contentAlignment,
        contentKey = contentKey,
        label = "OrbitCrossfade",
        content = { content(it) },
    )
}

/**
 * Shows or hides a small floating thing (a FAB, a badge, a label) by scaling it from 90% with a fade,
 * anchored at [origin] so it seems to grow out of its corner. It leaves faster than it came. [fast] puts the
 * enter on the fast specs too, for things that come and go tens of times a day.
 */
@Composable
fun OrbitPopVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    origin: TransformOrigin = TransformOrigin.Center,
    fast: Boolean = false,
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    val enterScale = if (fast) OrbitMotion.fastSpatial<Float>() else OrbitMotion.defaultSpatial()
    val enterFade = if (fast) OrbitMotion.fastEffects<Float>() else OrbitMotion.defaultEffects()
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = scaleIn(enterScale, initialScale = POP_FROM_SCALE, transformOrigin = origin) + fadeIn(enterFade),
        exit = scaleOut(OrbitMotion.fastSpatial(), targetScale = POP_FROM_SCALE, transformOrigin = origin) +
            fadeOut(OrbitMotion.fastEffects()),
        label = "OrbitPopVisibility",
        content = content,
    )
}

/**
 * Press feedback for custom tap targets (a [androidx.compose.material3.Surface] with a throttled click)
 * that don't morph like the M3 Expressive buttons: shrinks to 95% while [interactionSource] is pressed.
 */
@Composable
fun Modifier.pressScale(interactionSource: InteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, OrbitMotion.fastSpatial(), label = "pressScale")
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Scrolls to [index] in well under 300 ms whatever the distance: a long jump snaps to a couple of rows
 * short of the target first, then animates the last stretch, so the list never crawls through every row.
 */
suspend fun LazyListState.jumpToItem(index: Int) {
    jumpSnapIndex(firstVisibleItemIndex, index)?.let { scrollToItem(it) }
    animateScrollToItem(index)
}

/**
 * [animateListItem] for rows that arrive together (a "load more" that expands into replies): the row that
 * was [insertOrder]th among the new ones waits a few tens of milliseconds more, so the replies cascade in
 * from where they were loaded. Rows already on screen (null) animate as usual.
 */
@Composable
fun LazyItemScope.animateListItem(insertOrder: Int?, modifier: Modifier = Modifier): Modifier {
    val delayMs = (insertOrder ?: 0).coerceAtMost(STAGGER_MAX_STEPS) * STAGGER_STEP_MS
    val fadeIn = OrbitMotion.defaultEffects<Float>()
    return modifier.animateItem(
        fadeInSpec = if (delayMs == 0L) fadeIn else remember(fadeIn, delayMs) { DelayedSpec(fadeIn, delayMs * NANOS_PER_MS) },
        placementSpec = OrbitMotion.defaultSpatial<IntOffset>(),
        fadeOutSpec = OrbitMotion.fastEffects<Float>(),
    )
}

/**
 * The position of each key that is new since the previous [keys] (0 for the first new one, then 1, ...), for
 * [animateListItem]'s stagger. The first call has nothing to compare with, so it returns no new keys.
 */
@Composable
fun <K> rememberInsertOrder(keys: List<K>): Map<K, Int> {
    val previous = remember { arrayOfNulls<Set<K>>(1) }
    return remember(keys) {
        val before = previous[0]
        previous[0] = keys.toSet()
        if (before == null) emptyMap() else keys.filter { it !in before }.withIndex().associate { (i, key) -> key to i }
    }
}

private const val NANOS_PER_MS = 1_000_000L

/** [base] after holding its start value for [delayNanos]: a spring that starts a little later. */
private class DelayedSpec<T>(private val base: FiniteAnimationSpec<T>, private val delayNanos: Long) : FiniteAnimationSpec<T> {
    override fun <V : AnimationVector> vectorize(converter: TwoWayConverter<T, V>): VectorizedFiniteAnimationSpec<V> =
        DelayedVectorizedSpec(base.vectorize(converter), delayNanos)
}

private class DelayedVectorizedSpec<V : AnimationVector>(
    private val base: VectorizedFiniteAnimationSpec<V>,
    private val delayNanos: Long,
) : VectorizedFiniteAnimationSpec<V> {
    override fun getValueFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V): V =
        if (playTimeNanos < delayNanos) {
            initialValue
        } else {
            base.getValueFromNanos(playTimeNanos - delayNanos, initialValue, targetValue, initialVelocity)
        }

    override fun getVelocityFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V): V =
        if (playTimeNanos < delayNanos) {
            initialVelocity
        } else {
            base.getVelocityFromNanos(playTimeNanos - delayNanos, initialValue, targetValue, initialVelocity)
        }

    override fun getDurationNanos(initialValue: V, targetValue: V, initialVelocity: V): Long =
        delayNanos + base.getDurationNanos(initialValue, targetValue, initialVelocity)
}

/** The whole-body phases most screens go through; key an [OrbitCrossfade] on it so they fade into each other. */
enum class BodyPhase { Loading, Error, Content }
