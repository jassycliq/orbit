package com.jassycliq.orbit.core.designsystem.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset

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
