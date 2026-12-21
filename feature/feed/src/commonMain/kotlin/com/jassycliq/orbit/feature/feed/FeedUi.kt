package com.jassycliq.orbit.feature.feed

import com.jassycliq.orbit.core.keyboard.keyboardPane
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.components.ScrollToTopEffect
import com.jassycliq.orbit.core.designsystem.components.DetailPaneContent
import com.jassycliq.orbit.core.designsystem.components.LocalWindowAdaptiveInfo
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.pick_a_post
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.keyboard.ListCommands
import com.jassycliq.orbit.core.keyboard.NestedKeyCommands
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
    val directive = calculatePaneScaffoldDirective(LocalWindowAdaptiveInfo.current)
        .let { it.copy(horizontalPartitionSpacerSize = Dimens.space8) }
    val twoPane = directive.maxHorizontalPartitions > 1
    val paneNavigator = rememberListDetailPaneScaffoldNavigator(scaffoldDirective = directive)
    val listState = rememberLazyListState()
    // Re-tapping the tab or tapping the top bar scrolls this list to the top (and back).
    ScrollToTopEffect(listState)

    LaunchedEffect(state.selectedPost, twoPane) {
        if (state.selectedPost != null && twoPane) {
            paneNavigator.navigateTo(ListDetailPaneScaffoldRole.Detail)
        } else if (paneNavigator.canNavigateBack()) {
            paneNavigator.navigateBack()
        }
    }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ListDetailPaneScaffold(
            directive = directive,
            scaffoldState = paneNavigator.scaffoldState,
            listPane = {
                AnimatedPane(modifier = Modifier.keyboardPane(), content = { FeedListPane(state = state, listState = listState, twoPane = twoPane) })
            },
            detailPane = {
                AnimatedPane(modifier = Modifier.keyboardPane()) {
                    // Each newly picked post crossfades in, and its media flies in from its row (M35-M37).
                    DetailPaneContent(state.selectedPost, contentKey = { it?.postId }) { selected ->
                        if (selected != null) {
                            // The post's keys (paging, Find in Comments) go to the pane; ↓/↑ and Return stay with
                            // the list beside it, as on Apollo's iPad split view.
                            NestedKeyCommands(leaveToParents = ListCommands) {
                                CircuitContent(
                                    screen = selected,
                                    onNavEvent = { state.eventSink(FeedEvent.PaneNavigation(it)) },
                                )
                            }
                        } else {
                            Box(
                                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow),
                                contentAlignment = Alignment.Center,
                                content = { Text(stringResource(DsRes.string.pick_a_post), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                            )
                        }
                    }
                }
            },
        )
    }
}
