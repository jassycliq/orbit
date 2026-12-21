package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.action_downvote
import com.jassycliq.orbit.core.designsystem.resources.action_upvote
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.model.compactCount
import org.jetbrains.compose.resources.stringResource

/** The vote color for this direction in the current theme, or [default] when there's no vote. */
@Composable
@ReadOnlyComposable
fun VoteDirection.tint(default: Color): Color = when (this) {
    VoteDirection.Up -> OrbitColors.Upvote
    VoteDirection.Down -> OrbitColors.Downvote
    VoteDirection.None -> default
}

/** Score with up/down toggles; the count animates and takes the vote color. */
@Composable
fun VoteControls(
    score: Int,
    vote: VoteDirection,
    modifier: Modifier = Modifier,
    onVote: (VoteDirection) -> Unit,
) {
    val neutral = LocalContentColor.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconToggleButton(checked = vote == VoteDirection.Up, onCheckedChange = { onVote(vote.toggled(VoteDirection.Up)) }) {
            Icon(Icons.Filled.KeyboardArrowUp, stringResource(Res.string.action_upvote), tint = if (vote == VoteDirection.Up) OrbitColors.Upvote else neutral)
        }
        AnimatedContent(targetState = score) { value ->
            Text(compactCount(value), style = MaterialTheme.typography.labelLarge, color = vote.tint(neutral))
        }
        IconToggleButton(checked = vote == VoteDirection.Down, onCheckedChange = { onVote(vote.toggled(VoteDirection.Down)) }) {
            Icon(Icons.Filled.KeyboardArrowDown, stringResource(Res.string.action_downvote), tint = if (vote == VoteDirection.Down) OrbitColors.Downvote else neutral)
        }
    }
}
