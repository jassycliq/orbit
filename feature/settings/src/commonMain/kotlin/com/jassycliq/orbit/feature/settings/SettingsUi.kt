package com.jassycliq.orbit.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
                AnimatedPane(content = { CategoryList(state, shownInPane = shown.takeIf { twoPane }) })
            },
            detailPane = {
                AnimatedPane {
                    DetailPaneContent(
                        target = shown,
                        content = { page -> CircuitContent(screen = page, onNavEvent = { state.eventSink(SettingsEvent.PaneNavigation(it)) }) },
                    )
                }
            },
        )
    }
}

/** API keys, then the categories. [shownInPane] is the page open beside the list, or null on phones. */
@Composable
private fun CategoryList(state: SettingsState, shownInPane: Any?, modifier: Modifier = Modifier) {
    val scrollBehavior = rememberOrbitTopBarScroll()
    val inline = shownInPane != null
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
                item {
                    ApiKeysRow(
                        configured = state.redditKeyConfigured,
                        selected = shownInPane is ApiKeysScreen,
                        flies = !inline,
                        onClick = { state.eventSink(SettingsEvent.OpenApiKeys(inline)) },
                    )
                }
                item(content = { OrbitDivider() })
                items(SettingsCategory.entries, key = { it.name }) { category ->
                    CategoryRow(
                        category = category,
                        selected = (shownInPane as? SettingsCategoryScreen)?.category == category,
                        flies = !inline,
                        onClick = { state.eventSink(SettingsEvent.OpenCategory(category, inline)) },
                    )
                }
            }
        }
    }
}
