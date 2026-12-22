package com.jassycliq.orbit.feature.communities

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.components.ScrollToTopEffect
import com.jassycliq.orbit.core.designsystem.components.rememberKeyboardList
import com.jassycliq.orbit.core.designsystem.components.AccountSwitcherSection
import com.jassycliq.orbit.core.designsystem.components.ActionSheet
import com.jassycliq.orbit.core.designsystem.components.EmptyState
import com.jassycliq.orbit.core.designsystem.components.ErrorState
import com.jassycliq.orbit.core.designsystem.components.OrbitLoadingRow
import com.jassycliq.orbit.core.designsystem.components.OrbitScaffold
import com.jassycliq.orbit.core.designsystem.components.OrbitTextButton
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBarSize
import com.jassycliq.orbit.core.designsystem.components.SheetAction
import com.jassycliq.orbit.core.designsystem.components.rememberOrbitTopBarScroll
import com.jassycliq.orbit.core.designsystem.components.scaffoldPadding
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_favorite
import com.jassycliq.orbit.core.designsystem.resources.action_unfavorite
import com.jassycliq.orbit.core.designsystem.resources.action_unsubscribe
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.animateListItem
import com.jassycliq.orbit.core.model.Multireddit
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.feature.communities.resources.Res
import com.jassycliq.orbit.feature.communities.resources.communities_about
import com.jassycliq.orbit.feature.communities.resources.communities_delete_multireddit
import com.jassycliq.orbit.feature.communities.resources.communities_done
import com.jassycliq.orbit.feature.communities.resources.communities_edit
import com.jassycliq.orbit.feature.communities.resources.communities_empty_message
import com.jassycliq.orbit.feature.communities.resources.communities_empty_title
import com.jassycliq.orbit.feature.communities.resources.communities_favorites
import com.jassycliq.orbit.feature.communities.resources.communities_go_to
import com.jassycliq.orbit.feature.communities.resources.communities_is_default
import com.jassycliq.orbit.feature.communities.resources.communities_moderator
import com.jassycliq.orbit.feature.communities.resources.communities_multireddits
import com.jassycliq.orbit.feature.communities.resources.communities_search_hint
import com.jassycliq.orbit.feature.communities.resources.communities_set_default
import com.jassycliq.orbit.feature.communities.resources.communities_title_other
import com.jassycliq.orbit.feature.communities.resources.communities_title_reddit
import com.jassycliq.orbit.feature.communities.resources.community_name
import com.jassycliq.orbit.feature.communities.screen.CommunitiesScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** What a long-press opened the menu for. */
private sealed interface RowMenu {
    data class Community(val community: Subreddit, val subscribed: Boolean) : RowMenu
    data class Multi(val multireddit: Multireddit) : RowMenu
    data class Feed(val feed: String?, val label: String) : RowMenu
}

/**
 * Apollo's subreddit list, the page beside the Posts tab's feed. Rows open feeds; long-press opens a row's menu; Edit reorders
 * favorites and removes rows; the letter strip on the right jumps through the A-Z subscriptions.
 */
@CircuitInject(CommunitiesScreen::class, AppScope::class)
@Composable
fun CommunitiesUi(state: CommunitiesState, modifier: Modifier = Modifier) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            state.eventSink(CommunitiesEvent.MessageShown)
        }
    }
    val scrollBehavior = rememberOrbitTopBarScroll()
    val listState = rememberLazyListState()
    // Re-tapping the tab or tapping the top bar scrolls this list to the top (and back).
    ScrollToTopEffect(listState)
    // Hardware keyboard: paging and Home/End (rows here mix feeds, favorites and communities, so no row cursor).
    rememberKeyboardList(listState = listState, rows = IntRange.EMPTY, onOpen = {})
    val animations = rememberCoroutineScope()
    var menu by remember { mutableStateOf<RowMenu?>(null) }
    val canEdit = state.signedIn || state.favorites.isNotEmpty()
    // Where each letter's header sits in the list, for the section index.
    val headerIndex = remember { mutableMapOf<Char, Int>() }

    OrbitScaffold(
        modifier = modifier.fillMaxSize(),
        scrollBehavior = scrollBehavior,
        snackbar = snackbar,
        topBar = {
            OrbitTopBar(
                title = stringResource(if (state.isReddit) Res.string.communities_title_reddit else Res.string.communities_title_other),
                size = OrbitTopBarSize.Large,
                scrollBehavior = scrollBehavior,
            ) {
                if (canEdit) {
                    OrbitTextButton(
                        onClick = { state.eventSink(CommunitiesEvent.ToggleEditing) },
                        content = { Text(stringResource(if (state.editing) Res.string.communities_done else Res.string.communities_edit)) },
                    )
                }
            }
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().scaffoldPadding(padding).background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.TopCenter,
        ) {
            // The index sits beside the list (not over it), so it never covers a row's star.
            Row(Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxSize()) {
                LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Accounts for every service live here. Out of the way while searching the list.
                    if (state.query.isBlank()) {
                        item(key = "accounts") {
                            AccountSwitcherSection(
                                accounts = state.accounts,
                                onChange = { state.eventSink(CommunitiesEvent.ChangeAccount(it)) },
                                onAdd = { state.eventSink(CommunitiesEvent.AddAccount) },
                                modifier = Modifier.padding(horizontal = Dimens.pagePadding, vertical = Dimens.space8),
                            )
                        }
                    }
                    item(key = "search") {
                        CommunitySearchField(
                            query = state.query,
                            placeholder = stringResource(Res.string.communities_search_hint),
                            onQueryChange = { state.eventSink(CommunitiesEvent.QueryChanged(it)) },
                            onGo = { state.eventSink(CommunitiesEvent.GoToQuery) },
                            modifier = Modifier.padding(horizontal = Dimens.pagePadding, vertical = Dimens.space8),
                        )
                    }
                    if (state.query.isBlank()) {
                        item(key = "front") {
                            FrontPageRows(
                                onOpen = { state.eventSink(CommunitiesEvent.Open(it)) },
                                onMenu = { feed, label -> menu = RowMenu.Feed(feed, label) },
                            )
                        }
                    } else {
                        item(key = "go") {
                            val name = state.query.trim().removePrefix("r/")
                            FeedRow(stringResource(Res.string.communities_go_to, stringResource(Res.string.community_name, name)), Icons.Filled.Home) {
                                state.eventSink(CommunitiesEvent.GoToQuery)
                            }
                        }
                    }
                    favorites(state) { menu = it }
                    multireddits(state) { menu = it }
                    moderated(state) { menu = it }
                    headerIndex.clear()
                    var index = 2 + (if (state.query.isBlank()) 1 else 0) + (if (state.favorites.isNotEmpty()) 1 + state.favorites.size else 0) +
                        (if (state.multireddits.isNotEmpty()) 1 + state.multireddits.size else 0) +
                        (if (state.moderated.isNotEmpty()) 1 + state.moderated.size else 0)
                    state.sections.forEach { (letter, communities) ->
                        headerIndex[letter] = index
                        index += 1 + communities.size
                        stickyHeader(key = "h-$letter", contentType = "header", content = { SectionHeader(letter.toString()) })
                        itemsIndexed(communities, key = { _, c -> "s-" + c.name }, contentType = { _, _ -> "community" }) { _, community ->
                            CommunityRow(
                                community = community,
                                favorite = state.isFavorite(community.name),
                                onOpen = { state.eventSink(CommunitiesEvent.Open(community.name)) },
                                onMenu = { menu = RowMenu.Community(community, subscribed = true) },
                                onFavorite = { state.eventSink(CommunitiesEvent.SetFavorite(community.name, it)) },
                                onUnsubscribe = if (state.capabilities.canSubscribe) ({ state.eventSink(CommunitiesEvent.Unsubscribe(community)) }) else null,
                                modifier = animateListItem(),
                            )
                        }
                    }
                    when {
                        state.isLoading -> item(key = "loading", content = { OrbitLoadingRow() })
                        state.error != null -> item(
                            key = "error",
                            content = { ErrorState(state.error, onRetry = { state.eventSink(CommunitiesEvent.Refresh) }) },
                        )
                        state.sections.isEmpty() && state.favorites.isEmpty() && state.query.isBlank() -> item(key = "empty") {
                            EmptyState(
                                title = stringResource(Res.string.communities_empty_title),
                                message = stringResource(Res.string.communities_empty_message),
                            )
                        }
                    }
                }
                if (state.query.isBlank() && !state.editing) {
                    SectionIndex(
                        letters = state.sections.map { it.first },
                        onPick = { letter -> headerIndex[letter]?.let { animations.launch { listState.scrollToItem(it) } } },
                        modifier = Modifier.align(Alignment.CenterVertically).padding(vertical = Dimens.space16),
                    )
                }
            }
        }
    }

    menu?.let { open ->
        ActionSheet(actions = menuActions(open, state), onDismiss = { menu = null }, title = menuTitle(open))
    }
}

private fun LazyListScope.favorites(state: CommunitiesState, onMenu: (RowMenu) -> Unit) {
    if (state.favorites.isEmpty()) return
    item(key = "fav-header", contentType = "header", content = { SectionHeader(stringResource(Res.string.communities_favorites)) })
    val reorderable = state.editing && state.query.isBlank()
    itemsIndexed(state.favorites, key = { _, c -> "f-" + c.name }, contentType = { _, _ -> "community" }) { index, community ->
        CommunityRow(
            community = community,
            favorite = true,
            onOpen = { state.eventSink(CommunitiesEvent.Open(community.name)) },
            onMenu = { onMenu(RowMenu.Community(community, subscribed = state.sections.any { (_, list) -> community in list })) },
            onFavorite = { state.eventSink(CommunitiesEvent.SetFavorite(community.name, it)) },
            reorder = if (reorderable) Reorder(index, state.favorites.size) { from, to -> state.eventSink(CommunitiesEvent.MoveFavorite(from, to)) } else null,
            modifier = animateListItem(),
        )
    }
}

private fun LazyListScope.multireddits(state: CommunitiesState, onMenu: (RowMenu) -> Unit) {
    if (state.multireddits.isEmpty()) return
    item(key = "multi-header", contentType = "header", content = { SectionHeader(stringResource(Res.string.communities_multireddits)) })
    itemsIndexed(state.multireddits, key = { _, m -> "m-" + m.path }, contentType = { _, _ -> "multi" }) { _, multi ->
        MultiredditRow(
            multireddit = multi,
            editing = state.editing,
            onOpen = { state.eventSink(CommunitiesEvent.Open(multi.feed, multi.name)) },
            onMenu = { onMenu(RowMenu.Multi(multi)) },
            onDelete = { state.eventSink(CommunitiesEvent.DeleteMultireddit(multi)) },
            modifier = animateListItem(),
        )
    }
}

/** Apollo's Moderator section, between multireddits and the A-Z subscriptions. */
private fun LazyListScope.moderated(state: CommunitiesState, onMenu: (RowMenu) -> Unit) {
    if (state.moderated.isEmpty()) return
    item(key = "mod-header", contentType = "header", content = { SectionHeader(stringResource(Res.string.communities_moderator)) })
    itemsIndexed(state.moderated, key = { _, c -> "mod-" + c.name }, contentType = { _, _ -> "community" }) { _, community ->
        CommunityRow(
            community = community,
            favorite = state.isFavorite(community.name),
            onOpen = { state.eventSink(CommunitiesEvent.Open(community.name)) },
            onMenu = {
                val subscribed = state.sections.any { (_, list) -> list.any { it.name.equals(community.name, ignoreCase = true) } }
                onMenu(RowMenu.Community(community, subscribed = subscribed))
            },
            onFavorite = { state.eventSink(CommunitiesEvent.SetFavorite(community.name, it)) },
            modifier = animateListItem(),
        )
    }
}

@Composable
private fun menuTitle(menu: RowMenu): String = when (menu) {
    is RowMenu.Community -> stringResource(Res.string.community_name, menu.community.name)
    is RowMenu.Multi -> menu.multireddit.name
    is RowMenu.Feed -> menu.label
}

@Composable
private fun menuActions(menu: RowMenu, state: CommunitiesState): List<SheetAction> {
    val defaultLabel = stringResource(Res.string.communities_set_default)
    val isDefaultLabel = stringResource(Res.string.communities_is_default)
    fun setDefault(feed: DefaultFeed, label: String) = SheetAction(
        label = if (state.defaultFeed == feed) isDefaultLabel else defaultLabel,
        icon = Icons.Filled.Home,
        selected = state.defaultFeed == feed,
    ) { state.eventSink(CommunitiesEvent.SetDefault(feed, label)) }
    return when (menu) {
        is RowMenu.Feed -> listOf(setDefault(DefaultFeed(menu.feed), menu.label))
        is RowMenu.Multi -> listOfNotNull(
            menu.multireddit.feed?.let { setDefault(DefaultFeed(it, menu.multireddit.name), menu.multireddit.name) },
            SheetAction(stringResource(Res.string.communities_delete_multireddit), Icons.Filled.Delete, destructive = true) {
                state.eventSink(CommunitiesEvent.DeleteMultireddit(menu.multireddit))
            },
        )
        is RowMenu.Community -> {
            val name = menu.community.name
            val label = stringResource(Res.string.community_name, name)
            val favorite = state.isFavorite(name)
            buildList {
                add(
                    SheetAction(stringResource(if (favorite) DsRes.string.action_unfavorite else DsRes.string.action_favorite), Icons.Filled.Star) {
                        state.eventSink(CommunitiesEvent.SetFavorite(name, !favorite))
                    },
                )
                add(setDefault(DefaultFeed(name), label))
                if (state.capabilities.hasCommunityInfo) {
                    add(SheetAction(stringResource(Res.string.communities_about), Icons.Filled.Info) { state.eventSink(CommunitiesEvent.OpenAbout(name)) })
                }
                if (menu.subscribed && state.capabilities.canSubscribe) {
                    add(
                        SheetAction(stringResource(DsRes.string.action_unsubscribe), Icons.Filled.Delete, destructive = true) {
                            state.eventSink(CommunitiesEvent.Unsubscribe(menu.community))
                        },
                    )
                }
            }
        }
    }
}
