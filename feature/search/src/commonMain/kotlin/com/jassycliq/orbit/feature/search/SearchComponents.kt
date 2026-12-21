package com.jassycliq.orbit.feature.search

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.Alignment
import com.jassycliq.orbit.core.designsystem.components.OrbitIconButton
import com.jassycliq.orbit.core.designsystem.components.OrbitTextButton
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_clear
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.feature.search.resources.search_clear_recent
import com.jassycliq.orbit.feature.search.resources.search_go_to_subreddit
import com.jassycliq.orbit.feature.search.resources.search_go_to_user
import com.jassycliq.orbit.feature.search.resources.search_hint_communities
import com.jassycliq.orbit.feature.search.resources.search_posts_with
import com.jassycliq.orbit.feature.search.resources.search_recent
import com.jassycliq.orbit.feature.search.resources.search_remove_recent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.OrbitListItem
import com.jassycliq.orbit.core.designsystem.components.OrbitTextField
import com.jassycliq.orbit.core.designsystem.components.OrbitTextFieldStyle
import com.jassycliq.orbit.core.designsystem.components.RemoteImage
import com.jassycliq.orbit.core.designsystem.components.LocalSharedElementSources
import com.jassycliq.orbit.core.designsystem.components.orbitSharedBounds
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.navigation.SubredditNameKey
import com.jassycliq.orbit.feature.search.resources.Res
import com.jassycliq.orbit.feature.search.resources.search_all
import com.jassycliq.orbit.feature.search.resources.search_front_page
import com.jassycliq.orbit.feature.search.resources.search_hint
import com.jassycliq.orbit.feature.search.resources.search_popular
import kotlin.random.Random
import org.jetbrains.compose.resources.stringResource

@Composable
fun SearchField(
    query: String,
    canSearchPosts: Boolean,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onSubmit: (String) -> Unit,
) {
    OrbitTextField(
        value = query,
        onValueChange = onQueryChange,
        style = OrbitTextFieldStyle.Search,
        leadingIcon = Icons.Filled.Search,
        placeholder = stringResource(if (canSearchPosts) Res.string.search_hint else Res.string.search_hint_communities),
        singleLine = true,
        trailing = if (query.isEmpty()) null else {
            { OrbitIconButton(onClick = { onQueryChange("") }, content = { Icon(Icons.Filled.Close, stringResource(DsRes.string.action_clear)) }) }
        },
        keyboardOptions = KeyboardOptions(imeAction = if (canSearchPosts) ImeAction.Search else ImeAction.Go, autoCorrectEnabled = false),
        keyboardActions = KeyboardActions(onSearch = { onSubmit(query) }, onGo = { onSubmit(query) }),
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * The rows above the results while you type: search posts for the text, and go straight to the community or
 * user of that [name] (null when the text can't be a name).
 */
@Composable
fun QueryActions(query: String, name: String?, canSearchPosts: Boolean, canGoToUser: Boolean, onEvent: (SearchEvent) -> Unit) {
    Column {
        if (canSearchPosts) {
            Shortcut(stringResource(Res.string.search_posts_with, query), Icons.Filled.Search) { onEvent(SearchEvent.SearchPosts(query)) }
        }
        if (name != null) {
            @Suppress("DEPRECATION")
            Shortcut(stringResource(Res.string.search_go_to_subreddit, name), Icons.Filled.List) { onEvent(SearchEvent.Open(name)) }
            if (canGoToUser) Shortcut(stringResource(Res.string.search_go_to_user, name), Icons.Filled.Person) { onEvent(SearchEvent.OpenUser(name)) }
        }
    }
}

@Composable
fun RecentHeader(onClear: () -> Unit, modifier: Modifier = Modifier) {
    // Bottom-aligned so the button's label sits on the header's baseline row.
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        ListHeader(stringResource(Res.string.search_recent), Modifier.weight(1f))
        OrbitTextButton(
            onClick = onClear,
            modifier = Modifier.padding(end = Dimens.space8),
            content = { Text(stringResource(Res.string.search_clear_recent)) },
        )
    }
}

@Composable
fun RecentRow(query: String, onClick: () -> Unit, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    OrbitListItem(
        headline = query,
        modifier = modifier,
        leading = { Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        trailing = {
            OrbitIconButton(
                onClick = onRemove,
                content = { Icon(Icons.Filled.Close, stringResource(Res.string.search_remove_recent, query)) },
            )
        },
        onClick = onClick,
    )
}

@Composable
fun UserRow(user: UserProfile, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OrbitListItem(
        headline = "u/${user.name}",
        supporting = user.description.takeIf { it.isNotBlank() },
        supportingMaxLines = 2,
        leading = {
            if (user.iconUrl != null) {
                RemoteImage(user.iconUrl, null, Modifier.size(40.dp).clip(CircleShape))
            } else {
                Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        modifier = modifier,
        onClick = onClick,
    )
}

@Composable
fun ShortcutRows(modifier: Modifier = Modifier, onOpen: (String?) -> Unit) {
    Column(modifier) {
        Shortcut(stringResource(Res.string.search_front_page), Icons.Filled.Home) { onOpen(null) }
        Shortcut(stringResource(Res.string.search_popular), Icons.Filled.Star) { onOpen("popular") }
        @Suppress("DEPRECATION")
        Shortcut(stringResource(Res.string.search_all), Icons.Filled.List) { onOpen("all") }
    }
}

@Composable
private fun Shortcut(label: String, icon: ImageVector, onClick: () -> Unit) {
    OrbitListItem(
        headline = label,
        leading = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        onClick = onClick,
    )
}

@Composable
fun ListHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = Dimens.pagePadding, top = Dimens.space16, bottom = Dimens.space4),
    )
}

@Composable
fun SubredditRow(subreddit: Subreddit, modifier: Modifier = Modifier, onClick: () -> Unit) {
    // The name flies into the subreddit feed's title; a subreddit can be listed twice, so claim this row.
    val key = SubredditNameKey(subreddit.name)
    val source = rememberSaveable { Random.nextLong() }
    val sources = LocalSharedElementSources.current
    OrbitListItem(
        headline = { Text("r/${subreddit.name}", Modifier.orbitSharedBounds(key, source = source)) },
        supporting = subreddit.publicDescription.takeIf { it.isNotBlank() }?.let { { Text(it, maxLines = 2) } },
        leading = { RemoteImage(subreddit.iconUrl, null, Modifier.size(40.dp).clip(CircleShape)) },
        modifier = modifier,
        onClick = {
            sources.claim(key, source)
            onClick()
        },
    )
}
