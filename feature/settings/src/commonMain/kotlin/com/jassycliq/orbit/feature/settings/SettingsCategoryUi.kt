package com.jassycliq.orbit.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.components.OrbitScaffold
import com.jassycliq.orbit.core.designsystem.theme.animateListItem
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBarSize
import com.jassycliq.orbit.core.designsystem.components.orbitSharedBounds
import com.jassycliq.orbit.core.designsystem.components.rememberOrbitTopBarScroll
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.feature.settings.screen.SettingsCategoryScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

/** One category's page: its title flies in from the row you tapped, then only that category's rows. */
@CircuitInject(SettingsCategoryScreen::class, AppScope::class)
@Composable
fun SettingsCategoryUi(state: SettingsCategoryState, modifier: Modifier = Modifier) {
    val scrollBehavior = rememberOrbitTopBarScroll()
    val linkHandling = rememberLinkHandling()
    OrbitScaffold(
        modifier = modifier.fillMaxSize(),
        scrollBehavior = scrollBehavior,
        topBar = {
            OrbitTopBar(
                title = state.category.title(),
                titleModifier = if (state.inPane) Modifier else Modifier.orbitSharedBounds(SettingsTitleKey(state.category)),
                size = OrbitTopBarSize.Large,
                onNavigate = { state.eventSink(SettingsCategoryEvent.Back) }.takeUnless { state.inPane },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.TopCenter) {
            val items = settingItems(
                category = state.category,
                values = state.values,
                linkHandling = linkHandling,
                onCheckForUpdates = { state.eventSink(SettingsCategoryEvent.CheckForUpdates) },
                onOpenBlockedUsers = { state.eventSink(SettingsCategoryEvent.OpenBlockedUsers) },
                onChange = { state.eventSink(SettingsCategoryEvent.Change(it)) },
            )
            LazyColumn(Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth(), contentPadding = padding) {
                items(items, key = { it.key }, itemContent = { item -> Box(animateListItem(), content = { item.content() }) })
            }
        }
    }
}
