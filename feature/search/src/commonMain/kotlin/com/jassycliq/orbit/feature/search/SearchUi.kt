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
import com.jassycliq.orbit.feature.search.screen.SearchScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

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
            if (state.isLoading) item { LinearWavyProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = Dimens.pagePadding)) }
            state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(Dimens.pagePadding)) } }
            if (state.query.isBlank()) {
                item { ShortcutRows { state.eventSink(SearchEvent.Open(it)) } }
                if (state.subscriptions.isNotEmpty()) {
                    item { ListHeader("Subscriptions") }
                    items(state.subscriptions, key = { "sub-" + it.name }) { sub ->
                        SubredditRow(sub) { state.eventSink(SearchEvent.Open(sub.name)) }
                    }
                }
            } else {
                if (state.results.isEmpty() && !state.isLoading && state.error == null) {
                    val name = state.query.trim().removePrefix("r/")
                    item(key = "empty") {
                        EmptyState(
                            title = "No subreddits match",
                            message = "Check the spelling, or go straight to r/$name if you know it exists.",
                            actionLabel = "Go to r/$name",
                            onAction = { state.eventSink(SearchEvent.Open(name)) },
                        )
                    }
                }
                items(state.results, key = { "res-" + it.name }) { sub ->
                    SubredditRow(sub) { state.eventSink(SearchEvent.Open(sub.name)) }
                }
            }
        }
    }
}
