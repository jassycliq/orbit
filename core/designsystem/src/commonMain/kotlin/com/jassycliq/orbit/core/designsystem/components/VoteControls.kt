package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.action_downvote
import com.jassycliq.orbit.core.designsystem.resources.action_upvote
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.designsystem.theme.OrbitMotion
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.model.compactCount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The vote color for this direction in the current theme, or [default] when there's no vote. */
@Composable
@ReadOnlyComposable
fun VoteDirection.tint(default: Color): Color = when (this) {
    VoteDirection.Up -> OrbitColors.Upvote
    VoteDirection.Down -> OrbitColors.Downvote
    VoteDirection.None -> default
}

/**
 * Score with up/down toggles. Tapping an arrow gives a haptic tick (on or off), the arrow pops with a
 * slight overshoot when it turns on, the buttons morph their shape while pressed, and the count rolls up
 * after an upvote and down after a downvote. Where the source can't vote ([canVote] false) only the score
 * shows; where it has no downvotes ([canDownvote] false) the down arrow leaves. [vertical] stacks them
 * (up, score, down), as on compact feed rows.
 */
@Composable
fun VoteControls(
    score: Int,
    vote: VoteDirection,
    modifier: Modifier = Modifier,
    canVote: Boolean = true,
    canDownvote: Boolean = true,
    vertical: Boolean = false,
    onVote: (VoteDirection) -> Unit,
) {
    val neutral = LocalContentColor.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val pop = OrbitMotion.fastSpatial<Float>()
    val upScale = remember { Animatable(1f) }
    val downScale = remember { Animatable(1f) }
    fun toggle(direction: VoteDirection, scale: Animatable<Float, *>) {
        val next = vote.toggled(direction)
        val on = next == direction
        haptics.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        if (on) scope.pop(scale, pop)
        onVote(next)
    }
    val arrange: @Composable (@Composable () -> Unit) -> Unit = { items ->
        if (vertical) {
            Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, content = { items() })
        } else {
            Row(modifier, verticalAlignment = Alignment.CenterVertically, content = { items() })
        }
    }
    arrange {
        if (canVote) VoteArrow(
            checked = vote == VoteDirection.Up,
            icon = Icons.Filled.KeyboardArrowUp,
            label = stringResource(Res.string.action_upvote),
            tint = if (vote == VoteDirection.Up) OrbitColors.Upvote else neutral,
            scale = { upScale.value },
            onToggle = { toggle(VoteDirection.Up, upScale) },
        )
        val roll = OrbitMotion.fastSpatial<IntOffset>()
        val fadeIn = OrbitMotion.fastEffects<Float>()
        AnimatedContent(
            targetState = score,
            transitionSpec = {
                // Up: the new number comes in from below; down: from above.
                val sign = if (targetState > initialState) 1 else -1
                (slideInVertically(roll) { sign * it } + fadeIn(fadeIn))
                    .togetherWith(slideOutVertically(roll) { -sign * it } + fadeOut(fadeIn))
                    .using(SizeTransform(clip = true))
            },
            content = { value -> Text(compactCount(value), style = MaterialTheme.typography.labelLarge, color = vote.tint(neutral)) },
        )
        if (canVote && canDownvote) VoteArrow(
            checked = vote == VoteDirection.Down,
            icon = Icons.Filled.KeyboardArrowDown,
            label = stringResource(Res.string.action_downvote),
            tint = if (vote == VoteDirection.Down) OrbitColors.Downvote else neutral,
            scale = { downScale.value },
            onToggle = { toggle(VoteDirection.Down, downScale) },
        )
    }
}

@Composable
private fun VoteArrow(
    checked: Boolean,
    icon: ImageVector,
    label: String,
    tint: Color,
    scale: () -> Float,
    onToggle: () -> Unit,
) {
    // throttleFirst: a quick double tap votes once instead of voting and undoing.
    val toggle = rememberThrottleFirst(onToggle)
    IconToggleButton(
        checked = checked,
        onCheckedChange = { toggle() },
        shapes = IconButtonDefaults.toggleableShapes(),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.graphicsLayer {
                scaleX = scale()
                scaleY = scale()
            },
        )
    }
}

/**
 * Kicks the arrow with an outward velocity and lets the fast spatial spring bring it back: it peaks near
 * 1.2x after ~40 ms and settles in ~150 ms, short enough for something done constantly. A spring from an
 * impulse (rather than 1 → 1.2 → 1 as two animations) also restarts cleanly on a quick double tap.
 */
private fun CoroutineScope.pop(scale: Animatable<Float, *>, spec: FiniteAnimationSpec<Float>) = launch {
    scale.animateTo(1f, spec, initialVelocity = VOTE_POP_VELOCITY)
}

/** Scale units per second; with the expressive fast spatial spring this peaks at about 1.2x. */
private const val VOTE_POP_VELOCITY = 11f
