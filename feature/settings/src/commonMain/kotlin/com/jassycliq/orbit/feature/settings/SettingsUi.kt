package com.jassycliq.orbit.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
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
import com.jassycliq.orbit.core.model.AutoplayMode
import com.jassycliq.orbit.core.model.JumpHorizontal
import com.jassycliq.orbit.core.model.JumpMode
import com.jassycliq.orbit.core.model.JumpVertical
import com.jassycliq.orbit.data.settings.CommentSettings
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
                    ChoiceRow(
                        title = "Autoplay GIFs & videos",
                        options = AutoplayMode.entries,
                        selected = state.appearance.autoplayMedia,
                        label = { it.label },
                        onSelect = { state.eventSink(SettingsEvent.SetAutoplayMedia(it)) },
                    )
                }
                item {
                    SwitchRow("Show GIF progress", state.appearance.showMediaProgress) { state.eventSink(SettingsEvent.SetShowMediaProgress(it)) }
                }
                commentSettings(state.comments) { state.eventSink(SettingsEvent.UpdateComments(it)) }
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

/** Apollo's General › Comments: the jump button, new-comment highlighting and auto-collapse. */
private fun LazyListScope.commentSettings(comments: CommentSettings, update: ((CommentSettings) -> CommentSettings) -> Unit) {
    item { SectionHeader("Comments") }
    item { SwitchRow("Show jump button", comments.showJumpButton) { on -> update { it.copy(showJumpButton = on) } } }
    if (comments.showJumpButton) {
        item {
            ChoiceRow("Jump button goes to", JumpMode.entries, comments.jumpMode, { it.label }) { mode ->
                update { it.copy(jumpMode = mode) }
            }
        }
        item {
            ChoiceRow("Jump button side", JumpHorizontal.entries, comments.jumpHorizontal, { it.name }) { side ->
                update { it.copy(jumpHorizontal = side) }
            }
        }
        item {
            ChoiceRow("Jump button height", JumpVertical.entries, comments.jumpVertical, { it.name }) { height ->
                update { it.copy(jumpVertical = height) }
            }
        }
    }
    item { SwitchRow("Highlight new comments", comments.highlightNewComments) { on -> update { it.copy(highlightNewComments = on) } } }
    item { SwitchRow("Collapse child comments on open", comments.autoCollapseChildren) { on -> update { it.copy(autoCollapseChildren = on) } } }
    item { SwitchRow("Collapse AutoModerator", comments.collapseAutoModerator) { on -> update { it.copy(collapseAutoModerator = on) } } }
    item { SwitchRow("Collapse pinned comments", comments.collapseStickied) { on -> update { it.copy(collapseStickied = on) } } }
}
