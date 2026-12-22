package com.jassycliq.orbit.feature.communities

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.jassycliq.orbit.core.designsystem.components.CommunityHeader
import com.jassycliq.orbit.core.designsystem.components.ErrorState
import com.jassycliq.orbit.core.designsystem.components.LoadingState
import com.jassycliq.orbit.core.designsystem.components.MarkdownText
import com.jassycliq.orbit.core.designsystem.components.OrbitDivider
import com.jassycliq.orbit.core.designsystem.components.OrbitDividerStyle
import com.jassycliq.orbit.core.designsystem.components.OrbitIconButton
import com.jassycliq.orbit.core.designsystem.components.OrbitListItem
import com.jassycliq.orbit.core.designsystem.components.OrbitLoadingRow
import com.jassycliq.orbit.core.designsystem.components.OrbitScaffold
import com.jassycliq.orbit.core.designsystem.components.OrbitTabRow
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.rememberOrbitTopBarScroll
import com.jassycliq.orbit.core.designsystem.components.rememberShareText
import com.jassycliq.orbit.core.designsystem.components.scaffoldPadding
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_share
import com.jassycliq.orbit.core.designsystem.resources.toast_link_copied
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitCrossfade
import com.jassycliq.orbit.core.model.relativeAge
import com.jassycliq.orbit.feature.communities.resources.Res
import com.jassycliq.orbit.feature.communities.resources.communities_about
import com.jassycliq.orbit.feature.communities.resources.community_created
import com.jassycliq.orbit.feature.communities.resources.community_moderators
import com.jassycliq.orbit.feature.communities.resources.community_moderators_empty
import com.jassycliq.orbit.feature.communities.resources.community_name
import com.jassycliq.orbit.feature.communities.resources.community_rules
import com.jassycliq.orbit.feature.communities.resources.community_rules_empty
import com.jassycliq.orbit.feature.communities.resources.community_sidebar_empty
import com.jassycliq.orbit.feature.communities.screen.CommunityInfoScreen
import com.jassycliq.orbit.feature.communities.screen.CommunityInfoScreen.Section
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import kotlin.time.Clock
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** Apollo's subreddit Sidebar: the header with Subscribe and Favorite, then About, Rules and Moderators tabs. */
@CircuitInject(CommunityInfoScreen::class, AppScope::class)
@Composable
fun CommunityInfoUi(state: CommunityInfoState, modifier: Modifier = Modifier) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val share = rememberShareText()
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            state.eventSink(CommunityInfoEvent.MessageShown)
        }
    }
    LaunchedEffect(state.externalUrl) {
        state.externalUrl?.let { url ->
            runCatching { uriHandler.openUri(url) }
            state.eventSink(CommunityInfoEvent.ExternalLinkOpened)
        }
    }
    val scrollBehavior = rememberOrbitTopBarScroll()
    OrbitScaffold(
        modifier = modifier.fillMaxSize(),
        scrollBehavior = scrollBehavior,
        snackbar = snackbar,
        topBar = {
            OrbitTopBar(
                title = stringResource(Res.string.community_name, state.name),
                onNavigate = { state.eventSink(CommunityInfoEvent.Back) },
                scrollBehavior = scrollBehavior,
            ) {
                OrbitIconButton(
                    onClick = {
                        if (share(state.webUrl)) scope.launch { snackbar.showSnackbar(getString(DsRes.string.toast_link_copied)) }
                    },
                    content = { Icon(Icons.Filled.Share, stringResource(DsRes.string.action_share)) },
                )
            }
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().scaffoldPadding(padding).background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.TopCenter,
        ) {
            OrbitCrossfade(state.isLoading to (state.error != null), contentAlignment = Alignment.TopCenter) { (loading, failed) ->
                when {
                    loading -> LoadingState()
                    failed -> ErrorState(state.error.orEmpty(), onRetry = { state.eventSink(CommunityInfoEvent.Retry) })
                    else -> InfoBody(state, onLink = { state.eventSink(CommunityInfoEvent.OpenLink(it)) })
                }
            }
        }
    }
}

@Composable
private fun InfoBody(state: CommunityInfoState, onLink: (String) -> Unit) {
    val info = state.info ?: return
    LazyColumn(Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth()) {
        item(key = "header") {
            CommunityHeader(
                info = info,
                favorite = state.isFavorite,
                onFavorite = { state.eventSink(CommunityInfoEvent.ToggleFavorite) },
                subscribing = state.subscribing,
                showBanner = true,
                onSubscribe = if (state.signedIn && state.capabilities.canSubscribe) ({ state.eventSink(CommunityInfoEvent.ToggleSubscribe) }) else null,
                onClick = { state.eventSink(CommunityInfoEvent.OpenFeed) },
            )
        }
        if (state.sections.size > 1) {
            item(key = "tabs") {
                OrbitTabRow(
                    tabs = state.sections,
                    selected = state.section,
                    label = { it.label() },
                    onSelect = { state.eventSink(CommunityInfoEvent.SelectSection(it)) },
                )
            }
        }
        when (state.section) {
            Section.About -> item(key = "about") {
                Column(Modifier.padding(Dimens.pagePadding), verticalArrangement = Arrangement.spacedBy(Dimens.space12)) {
                    if (info.community.title.isNotBlank()) Text(info.community.title, style = MaterialTheme.typography.titleMedium)
                    if (info.createdUtc > 0) {
                        Text(
                            stringResource(Res.string.community_created, relativeAge(info.createdUtc, Clock.System.now().epochSeconds)),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val text = info.sidebar.ifBlank { info.community.publicDescription }
                    if (text.isBlank()) {
                        Text(stringResource(Res.string.community_sidebar_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        MarkdownText(text, onLinkClick = onLink)
                    }
                }
            }
            Section.Rules -> {
                val rules = state.rules
                when {
                    rules == null -> item(key = "rules-loading", content = { OrbitLoadingRow() })
                    rules.isEmpty() -> item(key = "rules-empty", content = { EmptyLine(stringResource(Res.string.community_rules_empty)) })
                    else -> itemsIndexed(rules, key = { i, _ -> "rule-$i" }) { index, rule ->
                        Column(Modifier.padding(horizontal = Dimens.pagePadding, vertical = Dimens.space12), verticalArrangement = Arrangement.spacedBy(Dimens.space4)) {
                            Text("${index + 1}. ${rule.title}", style = MaterialTheme.typography.titleSmall) // not-ui-text: numbering around the source's own rule title
                            if (rule.description.isNotBlank()) MarkdownText(rule.description, onLinkClick = onLink)
                        }
                        OrbitDivider(style = OrbitDividerStyle.ListRow)
                    }
                }
            }
            Section.Moderators -> {
                val mods = state.moderators
                when {
                    mods == null -> item(key = "mods-loading", content = { OrbitLoadingRow() })
                    mods.isEmpty() -> item(key = "mods-empty", content = { EmptyLine(stringResource(Res.string.community_moderators_empty)) })
                    else -> itemsIndexed(
                        mods,
                        key = { _, m -> "mod-$m" },
                        itemContent = { _, mod -> OrbitListItem(headline = mod, onClick = { state.eventSink(CommunityInfoEvent.OpenUser(mod)) }) },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyLine(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(Dimens.pagePadding))
}

@Composable
private fun Section.label(): String = stringResource(
    when (this) {
        Section.About -> Res.string.communities_about
        Section.Rules -> Res.string.community_rules
        Section.Moderators -> Res.string.community_moderators
    },
)
