package com.jassycliq.orbit.feature.communities

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import com.jassycliq.orbit.core.designsystem.components.OrbitIconButton
import com.jassycliq.orbit.core.designsystem.components.OrbitListItem
import com.jassycliq.orbit.core.designsystem.components.OrbitTextField
import com.jassycliq.orbit.core.designsystem.components.OrbitTextFieldStyle
import com.jassycliq.orbit.core.designsystem.components.RemoteImage
import com.jassycliq.orbit.core.designsystem.components.SwipeAction
import com.jassycliq.orbit.core.designsystem.components.SwipeActions
import com.jassycliq.orbit.core.designsystem.components.throttledCombinedClickable
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_favorite
import com.jassycliq.orbit.core.designsystem.resources.action_unfavorite
import com.jassycliq.orbit.core.designsystem.resources.action_unsubscribe
import com.jassycliq.orbit.core.designsystem.resources.community_members
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.model.FeedTarget
import com.jassycliq.orbit.core.model.Multireddit
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.compactCount
import com.jassycliq.orbit.feature.communities.resources.Res
import com.jassycliq.orbit.feature.communities.resources.communities_all
import com.jassycliq.orbit.feature.communities.resources.communities_delete_multireddit
import com.jassycliq.orbit.feature.communities.resources.communities_home
import com.jassycliq.orbit.feature.communities.resources.communities_index
import com.jassycliq.orbit.feature.communities.resources.communities_move_down
import com.jassycliq.orbit.feature.communities.resources.communities_move_up
import com.jassycliq.orbit.feature.communities.resources.communities_popular
import com.jassycliq.orbit.feature.communities.resources.community_name
import org.jetbrains.compose.resources.stringResource

/** The list's search field: filters the list as you type; Go opens what you typed as a community. */
@Composable
internal fun CommunitySearchField(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onGo: () -> Unit,
) {
    OrbitTextField(
        value = query,
        onValueChange = onQueryChange,
        style = OrbitTextFieldStyle.Search,
        leadingIcon = Icons.Filled.Search,
        placeholder = placeholder,
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go, autoCorrectEnabled = false),
        keyboardActions = KeyboardActions(onGo = { onGo() }),
        modifier = modifier.fillMaxWidth(),
    )
}

/** Home, Popular and All, the rows above the communities. Long-press offers "Set as default feed". */
@Composable
internal fun FrontPageRows(onOpen: (feed: String?) -> Unit, onMenu: ((feed: String?, label: String) -> Unit)? = null) {
    Column {
        listOf(
            Triple(null, stringResource(Res.string.communities_home), Icons.Filled.Home),
            Triple(FeedTarget.POPULAR, stringResource(Res.string.communities_popular), Icons.Filled.ThumbUp),
            Triple(FeedTarget.ALL, stringResource(Res.string.communities_all), Icons.AutoMirrored.Filled.List),
        ).forEach { (feed, label, icon) ->
            FeedRow(label, icon, onLongClick = onMenu?.let { { it(feed, label) } }, onClick = { onOpen(feed) })
        }
    }
}

@Composable
internal fun FeedRow(label: String, icon: ImageVector, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    OrbitListItem(
        headline = { Text(label) },
        leading = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        modifier = Modifier.throttledCombinedClickable(onLongClick = onLongClick, onClick = onClick),
    )
}

@Composable
internal fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(start = Dimens.pagePadding, top = Dimens.space16, bottom = Dimens.space4)
            .semantics { heading() },
    )
}

/**
 * A community row: tap opens its feed, long-press opens its menu, the star toggles Favorite. Swiping left
 * unsubscribes (when [onUnsubscribe] is set). In Edit mode favorites get move buttons instead of the star.
 */
@Composable
internal fun CommunityRow(
    community: Subreddit,
    favorite: Boolean,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
    onFavorite: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onUnsubscribe: (() -> Unit)? = null,
    reorder: Reorder? = null,
) {
    val unsubscribe = onUnsubscribe?.let {
        SwipeAction(Icons.Filled.Delete, stringResource(DsRes.string.action_unsubscribe), MaterialTheme.colorScheme.error, it)
    }
    SwipeActions(modifier = modifier, trailingShort = unsubscribe, enabled = reorder == null) {
        OrbitListItem(
            headline = { Text(stringResource(Res.string.community_name, community.name)) },
            supporting = community.subscribers.takeIf { it > 0 }?.let { count ->
                { Text(stringResource(DsRes.string.community_members, compactCount(count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()))) }
            },
            leading = { CommunityIcon(community.iconUrl) },
            trailing = {
                if (reorder != null) {
                    ReorderButtons(reorder)
                } else {
                    FavoriteButton(favorite, onFavorite)
                }
            },
            modifier = Modifier.throttledCombinedClickable(onLongClick = onMenu, onClick = onOpen),
        )
    }
}

/** Edit mode's move buttons for the favorite at [index] of [count]. */
internal data class Reorder(val index: Int, val count: Int, val onMove: (from: Int, to: Int) -> Unit)

@Composable
private fun ReorderButtons(reorder: Reorder) {
    Row {
        OrbitIconButton(
            onClick = { reorder.onMove(reorder.index, reorder.index - 1) },
            enabled = reorder.index > 0,
            content = { Icon(Icons.Filled.KeyboardArrowUp, stringResource(Res.string.communities_move_up)) },
        )
        OrbitIconButton(
            onClick = { reorder.onMove(reorder.index, reorder.index + 1) },
            enabled = reorder.index < reorder.count - 1,
            content = { Icon(Icons.Filled.KeyboardArrowDown, stringResource(Res.string.communities_move_down)) },
        )
    }
}

@Composable
internal fun FavoriteButton(favorite: Boolean, onFavorite: (Boolean) -> Unit) {
    val label = stringResource(if (favorite) DsRes.string.action_unfavorite else DsRes.string.action_favorite)
    OrbitIconButton(
        onClick = { onFavorite(!favorite) },
        content = {
            Icon(
                Icons.Filled.Star,
                contentDescription = label,
                tint = if (favorite) OrbitColors.Save else MaterialTheme.colorScheme.outlineVariant,
            )
        },
    )
}

@Composable
internal fun CommunityIcon(url: String?, modifier: Modifier = Modifier) {
    RemoteImage(url, null, modifier.size(Dimens.touchTarget - Dimens.space8).clip(CircleShape))
}

/** A multireddit row: tap opens its communities as one feed; swipe left (or Edit mode's button) deletes it. */
@Composable
internal fun MultiredditRow(
    multireddit: Multireddit,
    editing: Boolean,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val deleteLabel = stringResource(Res.string.communities_delete_multireddit)
    SwipeActions(
        modifier = modifier,
        trailingShort = SwipeAction(Icons.Filled.Delete, deleteLabel, MaterialTheme.colorScheme.error, onDelete),
        enabled = !editing,
    ) {
        OrbitListItem(
            headline = { Text(multireddit.name) },
            supporting = { Text(multireddit.communities.joinToString(", "), maxLines = 1) },
            leading = { CommunityIcon(multireddit.iconUrl) },
            trailing = if (editing) {
                { OrbitIconButton(onClick = onDelete, content = { Icon(Icons.Filled.Delete, deleteLabel, tint = MaterialTheme.colorScheme.error) }) }
            } else {
                null
            },
            modifier = Modifier.throttledCombinedClickable(onLongClick = onMenu, onClick = onOpen),
        )
    }
}

/**
 * Apollo's A-Z section index down the right edge. Tapping or dragging over a letter jumps to its section;
 * the strip is a single 48dp-wide target, so small letters stay easy to hit.
 */
@Composable
internal fun SectionIndex(letters: List<Char>, onPick: (Char) -> Unit, modifier: Modifier = Modifier) {
    if (letters.size < 2) return
    val pick by rememberUpdatedState(onPick)
    val label = stringResource(Res.string.communities_index)
    fun letterAt(y: Float, height: Int): Char = letters[(y / height.coerceAtLeast(1) * letters.size).toInt().coerceIn(0, letters.lastIndex)]
    Column(
        verticalArrangement = Arrangement.spacedBy(Dimens.space2),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(Dimens.touchTarget)
            .semantics { contentDescription = label }
            .pointerInput(letters) { detectTapGestures { pick(letterAt(it.y, size.height)) } }
            .pointerInput(letters) { detectVerticalDragGestures { change, _ -> pick(letterAt(change.position.y, size.height)) } },
    ) {
        letters.forEach { letter ->
            Text(letter.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** A Jump Bar suggestion: icon and name, tap to open. */
@Composable
internal fun SwitcherRow(community: Subreddit, onClick: () -> Unit) {
    OrbitListItem(
        headline = stringResource(Res.string.community_name, community.name),
        supporting = community.title.takeIf { it.isNotBlank() && !it.equals(community.name, ignoreCase = true) },
        supportingMaxLines = 1,
        leading = { CommunityIcon(community.iconUrl) },
        transparent = true,
        onClick = onClick,
    )
}
