package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.keyboard.keyboardPane
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.components.DetailPaneContent
import com.jassycliq.orbit.core.designsystem.components.LocalWindowAdaptiveInfo
import com.jassycliq.orbit.core.designsystem.components.OrbitDivider
import com.jassycliq.orbit.core.designsystem.components.OrbitScaffold
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBarSize
import com.jassycliq.orbit.core.designsystem.components.rememberOrbitTopBarScroll
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.animateListItem
import com.jassycliq.orbit.feature.settings.resources.Res
import com.jassycliq.orbit.feature.settings.resources.settings_title
import com.jassycliq.orbit.feature.settings.screen.ApiKeysScreen
import com.jassycliq.orbit.feature.settings.screen.SettingsCategory
import com.jassycliq.orbit.feature.settings.screen.SettingsCategoryScreen
import com.jassycliq.orbit.feature.settings.screen.SettingsScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.CircuitContent
import dev.zacsweers.metro.AppScope
import org.jetbrains.compose.resources.stringResource

/**
 * The Settings tab: API keys and a short list of categories, each opening a page with only its settings.
 * On wide windows the page shows in a pane beside the list (the first category until you pick one).
 */
@CircuitInject(SettingsScreen::class, AppScope::class)
@Composable
fun SettingsUi(state: SettingsState, modifier: Modifier = Modifier) {
    val directive = calculatePaneScaffoldDirective(LocalWindowAdaptiveInfo.current)
        .let { it.copy(horizontalPartitionSpacerSize = Dimens.space8) }
    val twoPane = directive.maxHorizontalPartitions > 1
    val paneNavigator = rememberListDetailPaneScaffoldNavigator(scaffoldDirective = directive)
    val shown = state.selected ?: SettingsCategoryScreen(SettingsCategory.entries.first(), inPane = true)

    LaunchedEffect(twoPane) {
        if (twoPane) {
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
                AnimatedPane(modifier = Modifier.keyboardPane(), content = { CategoryList(state, shownInPane = shown.takeIf { twoPane }) })
            },
            detailPane = {
                AnimatedPane(modifier = Modifier.keyboardPane()) {
                    DetailPaneContent(
                        target = shown,
                        content = { page -> CircuitContent(screen = page, onNavEvent = { state.eventSink(SettingsEvent.PaneNavigation(it)) }) },
                    )
                }
            },
        )
    }
}

/**
 * The search field, then API keys and the categories. While there's a query, the settings that match it show
 * instead, live and grouped by category. [shownInPane] is the page open beside the list, or null on phones.
 */
@Composable
private fun CategoryList(state: SettingsState, shownInPane: Any?, modifier: Modifier = Modifier) {
    val scrollBehavior = rememberOrbitTopBarScroll()
    val inline = shownInPane != null
    val linkHandling = rememberLinkHandling()
    val query = state.query.trim()
    val results = if (query.isEmpty()) null else searchResults(query, state, linkHandling)
    OrbitScaffold(
        modifier = modifier.fillMaxSize(),
        scrollBehavior = scrollBehavior,
        topBar = {
            OrbitTopBar(title = stringResource(Res.string.settings_title), size = OrbitTopBarSize.Large, scrollBehavior = scrollBehavior)
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.fillMaxWidth().then(if (inline) Modifier else Modifier.widthIn(max = Dimens.contentMaxWidth)),
                contentPadding = padding,
            ) {
                item(key = "search", content = { SettingsSearchField(state.query, onQueryChange = { state.eventSink(SettingsEvent.Search(it)) }) })
                when {
                    results == null -> categoryRows(state, shownInPane, inline)
                    results.isEmpty() -> item(key = "empty", content = { SearchEmpty(query) })
                    else -> results.forEach { (category, items) ->
                        item(key = "header:${category.name}", content = { SectionHeader(category.title(), animateListItem()) })
                        items(items, key = { "${category.name}:${it.key}" }, itemContent = { item -> Box(animateListItem(), content = { item.content() }) })
                    }
                }
            }
        }
    }
}

private fun LazyListScope.categoryRows(state: SettingsState, shownInPane: Any?, inline: Boolean) {
    item(key = "api_keys") {
        ApiKeysRow(
            configured = state.redditKeyConfigured,
            selected = shownInPane is ApiKeysScreen,
            flies = !inline,
            onClick = { state.eventSink(SettingsEvent.OpenApiKeys(inline)) },
        )
    }
    item(key = "divider", content = { OrbitDivider() })
    items(SettingsCategory.entries, key = { it.name }) { category ->
        CategoryRow(
            category = category,
            selected = (shownInPane as? SettingsCategoryScreen)?.category == category,
            flies = !inline,
            onClick = { state.eventSink(SettingsEvent.OpenCategory(category, inline)) },
            modifier = animateListItem(),
        )
    }
}

/**
 * Each category's settings that match [query]. A query that names the category (“comments”) brings all
 * of its rows.
 */
@Composable
private fun searchResults(query: String, state: SettingsState, linkHandling: LinkHandling?): List<Pair<SettingsCategory, List<SettingItem>>> =
    SettingsCategory.entries.mapNotNull { category ->
        key(category) {
            val items = settingItems(
                category = category,
                values = state.values,
                linkHandling = linkHandling,
                onCheckForUpdates = { state.eventSink(SettingsEvent.CheckForUpdates) },
                onOpenBlockedUsers = { state.eventSink(SettingsEvent.OpenBlockedUsers) },
                onChange = { state.eventSink(SettingsEvent.Change(it)) },
            )
            val shown = if (category.title().contains(query, ignoreCase = true)) items else items.filter { it.matches(query) }
            shown.takeIf { it.isNotEmpty() }?.let { category to it }
        }
    }
