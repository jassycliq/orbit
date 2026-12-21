package com.jassycliq.orbit.feature.communities

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.jassycliq.orbit.core.designsystem.components.OrbitProgressBar
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.FeedTarget
import com.jassycliq.orbit.feature.communities.resources.Res
import com.jassycliq.orbit.feature.communities.resources.communities_favorites
import com.jassycliq.orbit.feature.communities.resources.communities_go_to
import com.jassycliq.orbit.feature.communities.resources.community_name
import com.jassycliq.orbit.feature.communities.resources.switcher_hint
import com.jassycliq.orbit.feature.communities.resources.switcher_results
import com.jassycliq.orbit.feature.communities.screen.CommunitySwitcherScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import org.jetbrains.compose.resources.stringResource

/**
 * The Jump Bar's content, drawn inside the host's bottom sheet: a focused search field, then Home/Popular/All
 * and your favorites, or (while typing) matching favorites and subscriptions followed by search results.
 */
@CircuitInject(CommunitySwitcherScreen::class, AppScope::class)
@Composable
fun CommunitySwitcherUi(state: CommunitySwitcherState, modifier: Modifier = Modifier) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    LazyColumn(modifier.fillMaxWidth().imePadding()) {
        item(key = "field") {
            CommunitySearchField(
                query = state.query,
                placeholder = stringResource(Res.string.switcher_hint),
                onQueryChange = { state.eventSink(CommunitySwitcherEvent.QueryChanged(it)) },
                onGo = { state.eventSink(CommunitySwitcherEvent.Go) },
                modifier = Modifier.padding(horizontal = Dimens.pagePadding, vertical = Dimens.space8).focusRequester(focus),
            )
        }
        val typed = FeedTarget.normalize(state.query)
        if (typed == null) {
            item(key = "front", content = { FrontPageRows(onOpen = { state.eventSink(CommunitySwitcherEvent.Open(it)) }) })
            if (state.quick.isNotEmpty()) {
                item(key = "fav-header", content = { SectionHeader(stringResource(Res.string.communities_favorites)) })
            }
        } else {
            item(key = "go") {
                FeedRow(stringResource(Res.string.communities_go_to, stringResource(Res.string.community_name, typed)), Icons.Filled.Home) {
                    state.eventSink(CommunitySwitcherEvent.Go)
                }
            }
        }
        items(
            state.quick,
            key = { "q-" + it.name },
            itemContent = { community -> SwitcherRow(community, onClick = { state.eventSink(CommunitySwitcherEvent.Open(community.name)) }) },
        )
        if (state.isSearching) item(key = "progress", content = { OrbitProgressBar(Modifier.padding(Dimens.pagePadding)) })
        if (state.results.isNotEmpty()) {
            item(key = "res-header", content = { SectionHeader(stringResource(Res.string.switcher_results)) })
            items(
                state.results,
                key = { "r-" + it.name },
                itemContent = { community -> SwitcherRow(community, onClick = { state.eventSink(CommunitySwitcherEvent.Open(community.name)) }) },
            )
        }
    }
}
