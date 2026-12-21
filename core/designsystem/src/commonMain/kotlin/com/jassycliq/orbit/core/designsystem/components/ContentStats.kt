package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.action_ok
import com.jassycliq.orbit.core.designsystem.resources.stats_comment_details
import com.jassycliq.orbit.core.designsystem.resources.stats_details_hint
import com.jassycliq.orbit.core.designsystem.resources.stats_edited
import com.jassycliq.orbit.core.designsystem.resources.stats_edited_ago
import com.jassycliq.orbit.core.designsystem.resources.stats_post_details
import com.jassycliq.orbit.core.designsystem.resources.stats_posted
import com.jassycliq.orbit.core.designsystem.resources.stats_ratio
import com.jassycliq.orbit.core.designsystem.resources.stats_score
import com.jassycliq.orbit.core.designsystem.resources.stats_upvote_ratio
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.compactCount
import com.jassycliq.orbit.core.model.relativeAge
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * What Apollo's stats row and its details dialog show for a post or a comment: when it was posted and
 * edited, its score, and the upvote ratio where the source reports one.
 */
@Immutable
data class ContentStats(
    val createdUtcSeconds: Long,
    val editedUtcSeconds: Long?,
    val score: Int?,
    val upvotePercent: Int?,
    val isComment: Boolean,
) {
    /** Nothing to mark in the row: never edited and no ratio. */
    val isPlain: Boolean get() = editedUtcSeconds == null && upvotePercent == null
}

/** [scoreVisible] false where the score is hidden (a source without scores, or a hidden score). */
fun Post.stats(scoreVisible: Boolean = true): ContentStats = ContentStats(
    createdUtcSeconds = createdUtcSeconds,
    editedUtcSeconds = editedUtcSeconds,
    score = score.takeIf { scoreVisible },
    upvotePercent = upvoteRatio?.let { (it * 100).roundToInt().coerceIn(0, 100) },
    isComment = false,
)

fun CommentNode.Comment.stats(scoreVisible: Boolean = true): ContentStats = ContentStats(
    createdUtcSeconds = createdUtcSeconds,
    editedUtcSeconds = editedUtcSeconds,
    score = score.takeIf { scoreVisible },
    upvotePercent = null,
    isComment = true,
)

/**
 * The info row's edited pencil and "% upvoted" (Apollo's stats row). Either one opens the details dialog.
 * Nothing shows when the item was never edited and has no ratio. [leadingDot] draws the "·" separator.
 */
@Composable
fun ContentStatsRow(stats: ContentStats, nowSeconds: Long, modifier: Modifier = Modifier, leadingDot: Boolean = true) {
    if (stats.isPlain) return
    var details by remember { mutableStateOf(false) }
    val hint = stringResource(Res.string.stats_details_hint)
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .throttledClickable(role = Role.Button) { details = true }
            .semantics { contentDescription = hint }
            .padding(vertical = Dimens.space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.space4),
    ) {
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        if (leadingDot) Text("·", style = MaterialTheme.typography.labelMedium, color = color) // not-ui-text: separator
        if (stats.editedUtcSeconds != null) {
            Icon(Icons.Filled.Edit, stringResource(Res.string.stats_edited), Modifier.size(Dimens.iconInline), tint = color)
        }
        stats.upvotePercent?.let {
            Text(stringResource(Res.string.stats_upvote_ratio, it), style = MaterialTheme.typography.labelMedium, color = color)
        }
    }
    if (details) ContentStatsDialog(stats, nowSeconds, onDismiss = { details = false })
}

/** The details a stats row opens: posted, edited, score and % upvoted. */
@Composable
fun ContentStatsDialog(stats: ContentStats, nowSeconds: Long, onDismiss: () -> Unit) {
    val lines = buildList {
        add(stringResource(Res.string.stats_posted, relativeAge(stats.createdUtcSeconds, nowSeconds)))
        stats.editedUtcSeconds?.let { add(stringResource(Res.string.stats_edited_ago, relativeAge(it, nowSeconds))) }
        stats.score?.let { add(stringResource(Res.string.stats_score, compactCount(it))) }
        stats.upvotePercent?.let { add(stringResource(Res.string.stats_ratio, it)) }
    }
    OrbitAlertDialog(
        title = stringResource(if (stats.isComment) Res.string.stats_comment_details else Res.string.stats_post_details),
        confirmLabel = stringResource(Res.string.action_ok),
        onConfirm = onDismiss,
        onDismiss = onDismiss,
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(Dimens.space8),
                content = { lines.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) } },
            )
        },
    )
}
