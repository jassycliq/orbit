package com.jassycliq.orbit.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.data.settings.ThemeMode
import com.jassycliq.orbit.feature.settings.screen.SettingsScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

@CircuitInject(SettingsScreen::class, AppScope::class)
@Composable
fun SettingsUi(state: SettingsState, modifier: Modifier = Modifier) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = { LargeFlexibleTopAppBar(title = { Text("Settings") }, scrollBehavior = scrollBehavior) },
    ) { padding ->
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.TopCenter) {
            LazyColumn(Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth(), contentPadding = padding) {
                item { SectionHeader("Services") }
                item {
                    NavigationRow(
                        title = "API keys",
                        subtitle = if (state.redditKeyConfigured) "Reddit client ID set" else "Add your Reddit client ID to sign in",
                        onClick = { state.eventSink(SettingsEvent.OpenApiKeys) },
                    )
                }
                item { SectionHeader("Appearance") }
                item {
                    ChoiceRow(
                        title = "Theme",
                        options = ThemeMode.entries,
                        selected = state.appearance.themeMode,
                        label = { it.name },
                        onSelect = { state.eventSink(SettingsEvent.SetTheme(it)) },
                    )
                }
                item {
                    ChoiceRow(
                        title = "Post size",
                        options = PostLayout.entries,
                        selected = state.appearance.postLayout,
                        label = { it.name },
                        onSelect = { state.eventSink(SettingsEvent.SetPostLayout(it)) },
                    )
                }
                item { SectionHeader("Media") }
                item {
                    SwitchRow("Autoplay GIFs & videos", state.appearance.autoplayMedia) { state.eventSink(SettingsEvent.SetAutoplayMedia(it)) }
                }
                item {
                    SwitchRow("Show GIF progress", state.appearance.showMediaProgress) { state.eventSink(SettingsEvent.SetShowMediaProgress(it)) }
                }
                item { SectionHeader("Filters") }
                item {
                    SwitchRow("Blur NSFW previews", state.appearance.blurNsfw) { state.eventSink(SettingsEvent.SetBlurNsfw(it)) }
                }
                item {
                    SwitchRow("Blur spoiler previews", state.appearance.blurSpoilers) { state.eventSink(SettingsEvent.SetBlurSpoilers(it)) }
                }
            }
        }
    }
}
