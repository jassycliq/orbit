package com.jassycliq.orbit.core.designsystem.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import com.jassycliq.orbit.core.model.FoldAnimation

/**
 * Orbit's motion vocabulary, read from `MaterialTheme.motionScheme` (expressive, set in [OrbitTheme]) so
 * every animation shares the theme's springs (see the Motion section of `design/DESIGN.md`):
 *
 * - **Spatial** specs move or resize things and may overshoot; **effects** specs change color or opacity
 *   and never do.
 * - **Fast** for feedback seen tens of times a day (votes, swipes, toggles) and for exits; **default** for a
 *   component changing state; **slow** only for screen-level moves.
 *
 * Read the specs during composition and capture them for gesture callbacks. They are springs, so they keep
 * a fling's velocity and settle at once when the system's animator duration scale is 0.
 */
object OrbitMotion {
    @Composable
    @ReadOnlyComposable
    fun <T> fastSpatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastSpatialSpec()

    @Composable
    @ReadOnlyComposable
    fun <T> defaultSpatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultSpatialSpec()

    @Composable
    @ReadOnlyComposable
    fun <T> slowSpatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.slowSpatialSpec()

    @Composable
    @ReadOnlyComposable
    fun <T> fastEffects(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastEffectsSpec()

    @Composable
    @ReadOnlyComposable
    fun <T> defaultEffects(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultEffectsSpec()

    @Composable
    @ReadOnlyComposable
    fun <T> slowEffects(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.slowEffectsSpec()

    /**
     * A screen sliding over another (a tab's back and forward navigation). It never overshoots, so the
     * arriving screen doesn't uncover a gap at its edge as it lands.
     */
    fun <T> screenSlide(): FiniteAnimationSpec<T> = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

    /**
     * A row's parts flying into the pane beside the list, and back. Picking the next post happens tens of times a
     * session, so it lands in under 300 ms and never overshoots.
     */
    fun <T> paneFlight(): FiniteAnimationSpec<T> = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = PANE_FLIGHT_STIFFNESS)

    /**
     * The window folding or unfolding ([opening]). Never overshoots, as the layout would uncover its own edge, and
     * folding is quicker than unfolding: you're on your way out of the big screen, not settling into it.
     */
    fun <T> fold(animation: FoldAnimation, opening: Boolean): FiniteAnimationSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = when (animation) {
            FoldAnimation.SettleIn -> if (opening) 576f else 900f
            FoldAnimation.Book -> if (opening) 256f else 432f
            else -> if (opening) 400f else 676f
        },
    )

    /**
     * For everything a finger drives through a seekable transition (a swipe back or forward, predictive
     * back). Seeking maps the finger's fraction to the same point of every animation, so they must all be
     * linear and equally long, or a spring would race ahead of the finger.
     */
    fun <T> seekLinked(): FiniteAnimationSpec<T> = tween(SEEK_LINKED_MS, easing = LinearEasing)

    /** Light sweeping across a busy button, for as long as it's busy. A loop has no end to settle at, so it's timed, not a spring. */
    fun loadingSweep(): InfiniteRepeatableSpec<Float> = infiniteRepeatable(tween(LOADING_SWEEP_MS, easing = LinearEasing))

    private const val LOADING_SWEEP_MS = 1_300
    private const val PANE_FLIGHT_STIFFNESS = 700f
    private const val SEEK_LINKED_MS = 300
}

/**
 * Animates a lazy list row in, out and into its new place with the motion scheme: rows fade in and slide
 * on the default specs, and leave faster than they came. Use it on every list whose rows can disappear
 * (hide, filter, swipe actions, mark read) so the list moves instead of jumping. Put the row's divider
 * inside the same item so the two travel together.
 */
@Composable
fun LazyItemScope.animateListItem(modifier: Modifier = Modifier): Modifier = modifier.animateItem(
    fadeInSpec = OrbitMotion.defaultEffects<Float>(),
    placementSpec = OrbitMotion.defaultSpatial<IntOffset>(),
    fadeOutSpec = OrbitMotion.fastEffects<Float>(),
)
