package com.jassycliq.orbit.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.components.EmptyState
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.feature.search.resources.Res
import com.jassycliq.orbit.feature.search.resources.search_go_to_subreddit
import com.jassycliq.orbit.feature.search.resources.search_no_matches_message
import com.jassycliq.orbit.feature.search.resources.search_no_matches_title
import com.jassycliq.orbit.feature.search.resources.search_subscriptions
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
            item {
                SubredditSearchField(
                    query = state.query,
                    onQueryChange = { state.eventSink(SearchEvent.QueryChanged(it)) },
                    onSubmit = { if (it.isNotBlank()) state.eventSink(SearchEvent.Open(it.trim().removePrefix("r/"))) },
                    modifier = Modifier.padding(Dimens.pagePadding),
                )
            }
            if (state.isLoading) item(content = { LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = Dimens.pagePadding)) })
            state.error?.let { item(content = { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(Dimens.pagePadding)) }) }
            if (state.query.isBlank()) {
                item(content = { ShortcutRows { state.eventSink(SearchEvent.Open(it)) } })
                if (state.subscriptions.isNotEmpty()) {
                    item(content = { ListHeader(stringResource(Res.string.search_subscriptions)) })
                    items(
                        state.subscriptions,
                        key = { "sub-" + it.name },
                        itemContent = { sub -> SubredditRow(sub) { state.eventSink(SearchEvent.Open(sub.name)) } },
                    )
                }
            } else {
                if (state.results.isEmpty() && !state.isLoading && state.error == null) {
                    val name = state.query.trim().removePrefix("r/")
                    item(key = "empty") {
                        EmptyState(
                            title = stringResource(Res.string.search_no_matches_title),
                            message = stringResource(Res.string.search_no_matches_message, name),
                            actionLabel = stringResource(Res.string.search_go_to_subreddit, name),
                            onAction = { state.eventSink(SearchEvent.Open(name)) },
                        )
                    }
                }
                items(
                    state.results,
                    key = { "res-" + it.name },
                    itemContent = { sub -> SubredditRow(sub) { state.eventSink(SearchEvent.Open(sub.name)) } },
                )
            }
        }
    }
}
