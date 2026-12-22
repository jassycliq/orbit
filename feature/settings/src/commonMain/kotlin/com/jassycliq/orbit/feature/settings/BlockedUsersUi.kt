package com.jassycliq.orbit.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.components.EmptyState
import com.jassycliq.orbit.core.designsystem.components.ErrorState
import com.jassycliq.orbit.core.designsystem.components.LoadingState
import com.jassycliq.orbit.core.designsystem.components.OrbitListItem
import com.jassycliq.orbit.core.designsystem.components.OrbitPullToRefresh
import com.jassycliq.orbit.core.designsystem.components.OrbitScaffold
import com.jassycliq.orbit.core.designsystem.components.OrbitTextButton
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBarSize
import com.jassycliq.orbit.core.designsystem.components.rememberOrbitTopBarScroll
import com.jassycliq.orbit.core.designsystem.components.scaffoldPadding
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitCrossfade
import com.jassycliq.orbit.core.designsystem.theme.animateListItem
import com.jassycliq.orbit.feature.settings.resources.Res
import com.jassycliq.orbit.feature.settings.resources.blocked_empty
import com.jassycliq.orbit.feature.settings.resources.blocked_empty_message
import com.jassycliq.orbit.feature.settings.resources.blocked_title
import com.jassycliq.orbit.feature.settings.resources.blocked_unblock
import com.jassycliq.orbit.feature.settings.screen.BlockedUsersScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import org.jetbrains.compose.resources.stringResource

/** Your block list: tap a name for their profile, Unblock to take them off it. Pull to refresh. */
@CircuitInject(BlockedUsersScreen::class, AppScope::class)
@Composable
fun BlockedUsersUi(state: BlockedUsersState, modifier: Modifier = Modifier) {
    val scrollBehavior = rememberOrbitTopBarScroll()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            state.eventSink(BlockedUsersEvent.MessageShown)
        }
    }
    OrbitScaffold(
        modifier = modifier.fillMaxSize(),
        scrollBehavior = scrollBehavior,
        snackbar = snackbar,
        topBar = {
            OrbitTopBar(
                title = stringResource(Res.string.blocked_title),
                size = OrbitTopBarSize.Large,
                onNavigate = { state.eventSink(BlockedUsersEvent.Back) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).scaffoldPadding(padding), contentAlignment = Alignment.TopCenter) {
            OrbitCrossfade(BlockedListPhase.of(state), Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { phase ->
                when (phase) {
                    BlockedListPhase.Loading -> LoadingState()
                    BlockedListPhase.Error -> ErrorState(state.error.orEmpty(), onRetry = { state.eventSink(BlockedUsersEvent.Refresh) })
                    BlockedListPhase.Empty -> EmptyState(title = stringResource(Res.string.blocked_empty), message = stringResource(Res.string.blocked_empty_message))
                    BlockedListPhase.List -> OrbitPullToRefresh(isRefreshing = state.refreshing, onRefresh = { state.eventSink(BlockedUsersEvent.Refresh) }) {
                        LazyColumn(Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth().align(Alignment.TopCenter)) {
                            items(state.users.orEmpty(), key = { it.name }) { user ->
                                BlockedUserRow(
                                    name = user.name,
                                    onOpen = { state.eventSink(BlockedUsersEvent.OpenUser(user.name)) },
                                    onUnblock = { state.eventSink(BlockedUsersEvent.Unblock(user.name)) },
                                    modifier = animateListItem(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class BlockedListPhase {
    Loading,
    Error,
    Empty,
    List,
    ;

    companion object {
        fun of(state: BlockedUsersState): BlockedListPhase = when {
            state.error != null && state.users == null -> Error
            state.users == null -> Loading
            state.users.isEmpty() -> Empty
            else -> List
        }
    }
}

@Composable
fun BlockedUserRow(name: String, onOpen: () -> Unit, onUnblock: () -> Unit, modifier: Modifier = Modifier) {
    OrbitListItem(
        headline = "u/$name",
        trailing = {
            OrbitTextButton(onClick = onUnblock, content = { Text(stringResource(Res.string.blocked_unblock)) })
        },
        modifier = modifier,
        onClick = onOpen,
    )
}
