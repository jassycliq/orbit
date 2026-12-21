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
import com.jassycliq.orbit.core.model.LongSwipeTrigger
import com.jassycliq.orbit.core.model.FeedFilters
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.data.settings.ThemeMode
import com.jassycliq.orbit.feature.settings.screen.SettingsScreen
import com.jassycliq.orbit.feature.settings.resources.Res
import com.jassycliq.orbit.feature.settings.resources.long_swipe_far
import com.jassycliq.orbit.feature.settings.resources.long_swipe_normal
import com.jassycliq.orbit.feature.settings.resources.long_swipe_short
import com.jassycliq.orbit.feature.settings.resources.long_swipe_trigger
import com.jassycliq.orbit.feature.settings.resources.pure_black
import com.jassycliq.orbit.feature.settings.resources.pure_black_summary
import com.jassycliq.orbit.feature.settings.resources.section_gestures
import com.jassycliq.orbit.feature.settings.resources.wallpaper_colors
import com.jassycliq.orbit.feature.settings.resources.wallpaper_colors_summary
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.jassycliq.orbit.feature.settings.resources.settings_open_youtube_in_app
import com.jassycliq.orbit.feature.settings.resources.settings_smart_rotation_lock
import com.jassycliq.orbit.feature.settings.resources.settings_smart_rotation_lock_summary
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

@CircuitInject(SettingsScreen::class, AppScope::class)
@Composable
fun SettingsUi(state: SettingsState, modifier: Modifier = Modifier) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val linkHandling = rememberLinkHandling()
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
                linkHandling?.let { links -> item { LinkHandlingRow(links) } }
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
                if (state.dynamicColorAvailable) {
                    item {
                        SwitchRow(
                            title = stringResource(Res.string.wallpaper_colors),
                            subtitle = stringResource(Res.string.wallpaper_colors_summary),
                            checked = state.appearance.dynamicColor,
                        ) { state.eventSink(SettingsEvent.SetDynamicColor(it)) }
                    }
                }
                if (state.appearance.themeMode != ThemeMode.Light) {
                    item {
                        SwitchRow(
                            title = stringResource(Res.string.pure_black),
                            subtitle = stringResource(Res.string.pure_black_summary),
                            checked = state.appearance.pureBlack,
                        ) { state.eventSink(SettingsEvent.SetPureBlack(it)) }
                    }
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
                feedSettings(state.feed) { state.eventSink(SettingsEvent.UpdateFeed(it)) }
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
                item {
                    SwitchRow(stringResource(Res.string.settings_open_youtube_in_app), state.appearance.openYouTubeInApp) { on ->
                        state.eventSink(SettingsEvent.UpdateAppearance { it.copy(openYouTubeInApp = on) })
                    }
                }
                item {
                    SwitchRow(
                        stringResource(Res.string.settings_smart_rotation_lock),
                        state.appearance.smartRotationLock,
                        subtitle = stringResource(Res.string.settings_smart_rotation_lock_summary),
                    ) { on ->
                        state.eventSink(SettingsEvent.UpdateAppearance { it.copy(smartRotationLock = on) })
                    }
                }
                commentSettings(state.comments) { state.eventSink(SettingsEvent.UpdateComments(it)) }
                item { SectionHeader(stringResource(Res.string.section_gestures)) }
                item {
                    val labels = LongSwipeTrigger.entries.associateWith { stringResource(it.labelRes) }
                    ChoiceRow(
                        title = stringResource(Res.string.long_swipe_trigger),
                        options = LongSwipeTrigger.entries,
                        selected = state.appearance.longSwipeTrigger,
                        label = { labels.getValue(it) },
                        onSelect = { state.eventSink(SettingsEvent.SetLongSwipeTrigger(it)) },
                    )
                }
                item { SectionHeader("Filters") }
                item {
                    SwitchRow("Blur NSFW previews", state.appearance.blurNsfw) { state.eventSink(SettingsEvent.SetBlurNsfw(it)) }
                }
                item {
                    SwitchRow("Blur spoiler previews", state.appearance.blurSpoilers) { state.eventSink(SettingsEvent.SetBlurSpoilers(it)) }
                }
                filterSettings(state.feed.filters) { transform -> state.eventSink(SettingsEvent.UpdateFeed { it.copy(filters = transform(it.filters)) }) }
            }
        }
    }
}

/** Apollo's Mark Read / Hiding Posts and Hide Bars on Scroll, plus the per-subreddit post sizes you've set. */
private fun LazyListScope.feedSettings(feed: FeedSettings, update: ((FeedSettings) -> FeedSettings) -> Unit) {
    item { SectionHeader("Posts") }
    item { SwitchRow("Hide bars on scroll", feed.hideBarsOnScroll) { on -> update { it.copy(hideBarsOnScroll = on) } } }
    item { SwitchRow("Mark read on scroll", feed.markReadOnScroll) { on -> update { it.copy(markReadOnScroll = on) } } }
    item { SwitchRow("Show hide read button", feed.showHideReadButton) { on -> update { it.copy(showHideReadButton = on) } } }
    item { SwitchRow("Auto hide read posts", feed.autoHideRead) { on -> update { it.copy(autoHideRead = on) } } }
    if (feed.layoutByFeed.isNotEmpty()) {
        item {
            NavigationRow(
                title = "Reset post size per subreddit",
                subtitle = feed.layoutByFeed.entries.sortedBy { it.key }
                    .joinToString { (key, layout) -> "${if (key == "home") "Home" else "r/$key"}: ${layout.name}" },
                onClick = { update { it.copy(layoutByFeed = emptyMap()) } },
            )
        }
    }
}

/** Apollo's Filters & Blocks: keywords hide matching posts everywhere; subreddits drop out of All and Popular. */
private fun LazyListScope.filterSettings(filters: FeedFilters, update: ((FeedFilters) -> FeedFilters) -> Unit) {
    item {
        FilterListEditor(
            title = "Filtered keywords",
            hint = "Hides posts with this in the title, link or flair",
            items = filters.keywords,
            normalize = FeedFilters::normalizeKeyword,
            onAdd = { word -> update { it.withKeyword(word) } },
            onRemove = { word -> update { it.withoutKeyword(word) } },
        )
    }
    item {
        FilterListEditor(
            title = "Filtered subreddits",
            hint = "Left out of r/all and r/popular",
            items = filters.subreddits,
            normalize = FeedFilters::normalizeSubreddit,
            label = { "r/$it" },
            onAdd = { name -> update { it.withSubreddit(name) } },
            onRemove = { name -> update { it.withoutSubreddit(name) } },
        )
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

private val LongSwipeTrigger.labelRes: StringResource
    get() = when (this) {
        LongSwipeTrigger.Short -> Res.string.long_swipe_short
        LongSwipeTrigger.Normal -> Res.string.long_swipe_normal
        LongSwipeTrigger.Far -> Res.string.long_swipe_far
    }
