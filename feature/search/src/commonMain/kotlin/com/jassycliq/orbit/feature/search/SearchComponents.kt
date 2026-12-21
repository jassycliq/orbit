package com.jassycliq.orbit.feature.search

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
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.RemoteImage
import com.jassycliq.orbit.core.designsystem.components.SharedElementSources
import com.jassycliq.orbit.core.designsystem.components.orbitSharedBounds
import com.jassycliq.orbit.core.designsystem.components.throttledClickable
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
fun SubredditSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onSubmit: (String) -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        leadingIcon = { Icon(Icons.Filled.Search, null) },
        placeholder = { Text(stringResource(Res.string.search_hint)) },
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go, autoCorrectEnabled = false),
        keyboardActions = KeyboardActions(onGo = { onSubmit(query) }),
        modifier = modifier.fillMaxWidth(),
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
    ListItem(
        headlineContent = { Text(label) },
        leadingContent = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) },
        modifier = Modifier.throttledClickable(onClick = onClick),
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
    ListItem(
        headlineContent = { Text("r/${subreddit.name}", Modifier.orbitSharedBounds(key, source = source)) },
        supportingContent = subreddit.publicDescription.takeIf { it.isNotBlank() }?.let { { Text(it, maxLines = 2) } },
        leadingContent = {
            RemoteImage(subreddit.iconUrl, null, Modifier.size(40.dp).clip(CircleShape))
        },
        modifier = modifier.throttledClickable {
            SharedElementSources.claim(key, source)
            onClick()
        },
    )
}
