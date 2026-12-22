package com.jassycliq.orbit.feature.feed

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.components.OrbitListDetail
import com.jassycliq.orbit.core.designsystem.components.ScrollToTopEffect
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.pick_a_post
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.CircuitContent
import dev.zacsweers.metro.AppScope
import org.jetbrains.compose.resources.stringResource

/**
 * The post feed. On compact/medium windows it's a single list and opening a post pushes it; on expanded
 * windows (tablets, unfolded foldables, desktop) the post opens in a detail pane beside the list, which
 * is how Apollo's iPad split view behaves. Fold-aware via the hinge policy in the pane directive.
 */
@CircuitInject(FeedScreen::class, AppScope::class)
@Composable
fun FeedUi(state: FeedState, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    // Re-tapping the tab or tapping the top bar scrolls this list to the top (and back).
    ScrollToTopEffect(listState)

    OrbitListDetail(
        detail = state.selectedPost,
        onCloseDetail = { state.eventSink(FeedEvent.ClosePostPane) },
        emptyText = stringResource(DsRes.string.pick_a_post),
        modifier = modifier,
        contentKey = { it.postId },
        list = { twoPane -> FeedListPane(state = state, listState = listState, twoPane = twoPane) },
        detailContent = { selected -> CircuitContent(screen = selected, onNavEvent = { state.eventSink(FeedEvent.PaneNavigation(it)) }) },
    )
}
