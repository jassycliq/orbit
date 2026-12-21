package com.jassycliq.orbit.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.components.EmptyState
import com.jassycliq.orbit.core.designsystem.components.OrbitProgressBar
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.SearchNames
import com.jassycliq.orbit.feature.search.resources.Res
import com.jassycliq.orbit.feature.search.resources.search_communities
import com.jassycliq.orbit.feature.search.resources.search_go_to_subreddit
import com.jassycliq.orbit.feature.search.resources.search_no_matches_message
import com.jassycliq.orbit.feature.search.resources.search_no_matches_title
import com.jassycliq.orbit.feature.search.resources.search_subscriptions
import com.jassycliq.orbit.feature.search.resources.search_trending
import com.jassycliq.orbit.feature.search.resources.search_users
import com.jassycliq.orbit.feature.search.screen.SearchScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import org.jetbrains.compose.resources.stringResource

@CircuitInject(SearchScreen::class, AppScope::class)
@Composable
fun SearchUi(state: SearchState, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth()) {
            item(key = "field") {
                SearchField(
                    query = state.query,
                    canSearchPosts = state.canSearchPosts,
                    onQueryChange = { state.eventSink(SearchEvent.QueryChanged(it)) },
                    onSubmit = { submitted ->
                        val text = submitted.trim()
                        when {
                            text.isEmpty() -> Unit
                            // Where posts can't be searched, Search goes to the subreddit by name (the old behavior).
                            state.canSearchPosts -> state.eventSink(SearchEvent.SearchPosts(text))
                            else -> state.eventSink(SearchEvent.Open(text.removePrefix("r/")))
                        }
                    },
                    modifier = Modifier.padding(Dimens.pagePadding),
                )
            }
            if (state.isLoading) item(key = "loading", content = { OrbitProgressBar(Modifier.padding(horizontal = Dimens.pagePadding)) })
            state.error?.let { item(key = "error", content = { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(Dimens.pagePadding)) }) }
            if (state.query.isBlank()) idleSections(state) else resultSections(state)
        }
    }
}

/** Before typing: shortcuts, recent searches, trending and your subscriptions. */
private fun LazyListScope.idleSections(state: SearchState) {
    item(key = "shortcuts", content = { ShortcutRows { state.eventSink(SearchEvent.Open(it)) } })
    if (state.recent.isNotEmpty()) {
        item(key = "recent-header", content = { RecentHeader(onClear = { state.eventSink(SearchEvent.ClearRecent) }) })
        items(
            state.recent,
            key = { "recent-$it" },
            itemContent = { query ->
                RecentRow(
                    query = query,
                    onClick = { state.eventSink(SearchEvent.SearchPosts(query)) },
                    onRemove = { state.eventSink(SearchEvent.RemoveRecent(query)) },
                )
            },
        )
    }
    if (state.trending.isNotEmpty()) {
        item(key = "trending-header", content = { ListHeader(stringResource(Res.string.search_trending)) })
        items(
            state.trending,
            key = { "trending-" + it.name },
            itemContent = { sub -> SubredditRow(sub) { state.eventSink(SearchEvent.Open(sub.name)) } },
        )
    }
    if (state.subscriptions.isNotEmpty()) {
        item(key = "subs-header", content = { ListHeader(stringResource(Res.string.search_subscriptions)) })
        items(
            state.subscriptions,
            key = { "sub-" + it.name },
            itemContent = { sub -> SubredditRow(sub) { state.eventSink(SearchEvent.Open(sub.name)) } },
        )
    }
}

/** While typing: search posts / go-to rows, then matching communities and users. */
private fun LazyListScope.resultSections(state: SearchState) {
    val text = state.query.trim()
    val name = text.removePrefix("r/").removePrefix("u/")
    item(key = "actions") {
        QueryActions(
            query = text,
            name = name.takeIf(SearchNames::looksLikeName),
            canSearchPosts = state.canSearchPosts,
            canGoToUser = state.canSearchUsers && SearchNames.looksLikeName(name),
            onEvent = state.eventSink,
        )
    }
    if (state.results.isEmpty() && state.users.isEmpty() && !state.isLoading && state.error == null && SearchNames.looksLikeName(name)) {
        item(key = "empty") {
            EmptyState(
                title = stringResource(Res.string.search_no_matches_title),
                message = stringResource(Res.string.search_no_matches_message, name),
                actionLabel = stringResource(Res.string.search_go_to_subreddit, name),
                onAction = { state.eventSink(SearchEvent.Open(name)) },
            )
        }
    }
    if (state.results.isNotEmpty()) {
        item(key = "communities-header", content = { ListHeader(stringResource(Res.string.search_communities)) })
        items(
            state.results,
            key = { "res-" + it.name },
            itemContent = { sub -> SubredditRow(sub) { state.eventSink(SearchEvent.Open(sub.name)) } },
        )
    }
    if (state.users.isNotEmpty()) {
        item(key = "users-header", content = { ListHeader(stringResource(Res.string.search_users)) })
        items(
            state.users,
            key = { "user-" + it.name },
            itemContent = { user -> UserRow(user) { state.eventSink(SearchEvent.OpenUser(user.name)) } },
        )
    }
}
