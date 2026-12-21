package com.jassycliq.orbit.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.components.OrbitScaffold
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBar
import com.jassycliq.orbit.core.designsystem.components.OrbitTopBarSize
import com.jassycliq.orbit.core.designsystem.components.labelRes
import com.jassycliq.orbit.core.designsystem.components.rememberOrbitTopBarScroll
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.AutoplayMode
import com.jassycliq.orbit.core.model.FeedFilters
import com.jassycliq.orbit.core.model.JumpHorizontal
import com.jassycliq.orbit.core.model.JumpMode
import com.jassycliq.orbit.core.model.JumpVertical
import com.jassycliq.orbit.core.model.LongSwipeTrigger
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.data.settings.ThemeMode
import com.jassycliq.orbit.feature.settings.resources.Res
import com.jassycliq.orbit.feature.settings.resources.api_keys
import com.jassycliq.orbit.feature.settings.resources.api_keys_reddit_missing
import com.jassycliq.orbit.feature.settings.resources.api_keys_reddit_set
import com.jassycliq.orbit.feature.settings.resources.long_swipe_far
import com.jassycliq.orbit.feature.settings.resources.long_swipe_normal
import com.jassycliq.orbit.feature.settings.resources.long_swipe_short
import com.jassycliq.orbit.feature.settings.resources.long_swipe_trigger
import com.jassycliq.orbit.feature.settings.resources.pure_black
import com.jassycliq.orbit.feature.settings.resources.pure_black_summary
import com.jassycliq.orbit.feature.settings.resources.section_appearance
import com.jassycliq.orbit.feature.settings.resources.section_comments
import com.jassycliq.orbit.feature.settings.resources.section_filters
import com.jassycliq.orbit.feature.settings.resources.section_gestures
import com.jassycliq.orbit.feature.settings.resources.section_media
import com.jassycliq.orbit.feature.settings.resources.section_posts
import com.jassycliq.orbit.feature.settings.resources.section_services
import com.jassycliq.orbit.feature.settings.resources.settings_auto_hide_read
import com.jassycliq.orbit.feature.settings.resources.settings_exclude_subscriptions
import com.jassycliq.orbit.feature.settings.resources.settings_exclude_subscriptions_summary
import com.jassycliq.orbit.feature.settings.resources.settings_autoplay
import com.jassycliq.orbit.feature.settings.resources.settings_blur_nsfw
import com.jassycliq.orbit.feature.settings.resources.settings_blur_spoilers
import com.jassycliq.orbit.feature.settings.resources.settings_collapse_automod
import com.jassycliq.orbit.feature.settings.resources.settings_collapse_children
import com.jassycliq.orbit.feature.settings.resources.settings_collapse_pinned
import com.jassycliq.orbit.feature.settings.resources.settings_filtered_keywords
import com.jassycliq.orbit.feature.settings.resources.settings_filtered_keywords_hint
import com.jassycliq.orbit.feature.settings.resources.settings_filtered_subreddits
import com.jassycliq.orbit.feature.settings.resources.settings_filtered_subreddits_hint
import com.jassycliq.orbit.feature.settings.resources.settings_hide_bars_on_scroll
import com.jassycliq.orbit.feature.settings.resources.settings_upvote_on_save
import com.jassycliq.orbit.feature.settings.resources.settings_haptic_feedback
import com.jassycliq.orbit.feature.settings.resources.settings_highlight_new_comments
import com.jassycliq.orbit.feature.settings.resources.settings_jump_goes_to
import com.jassycliq.orbit.feature.settings.resources.settings_jump_height
import com.jassycliq.orbit.feature.settings.resources.settings_jump_side
import com.jassycliq.orbit.feature.settings.resources.settings_mark_read_on_scroll
import com.jassycliq.orbit.feature.settings.resources.settings_open_youtube_in_app
import com.jassycliq.orbit.feature.settings.resources.settings_post_size
import com.jassycliq.orbit.feature.settings.resources.settings_post_size_entry
import com.jassycliq.orbit.feature.settings.resources.settings_post_size_home
import com.jassycliq.orbit.feature.settings.resources.settings_reset_post_sizes
import com.jassycliq.orbit.feature.settings.resources.settings_show_gif_progress
import com.jassycliq.orbit.feature.settings.resources.settings_show_hide_read_button
import com.jassycliq.orbit.feature.settings.resources.settings_show_jump_button
import com.jassycliq.orbit.feature.settings.resources.settings_smart_rotation_lock
import com.jassycliq.orbit.feature.settings.resources.settings_smart_rotation_lock_summary
import com.jassycliq.orbit.feature.settings.resources.settings_theme
import com.jassycliq.orbit.feature.settings.resources.settings_title
import com.jassycliq.orbit.feature.settings.resources.wallpaper_colors
import com.jassycliq.orbit.feature.settings.resources.wallpaper_colors_summary
import com.jassycliq.orbit.feature.settings.screen.SettingsScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@CircuitInject(SettingsScreen::class, AppScope::class)
@Composable
fun SettingsUi(state: SettingsState, modifier: Modifier = Modifier) {
    val scrollBehavior = rememberOrbitTopBarScroll()
    val linkHandling = rememberLinkHandling()
    OrbitScaffold(
        modifier = modifier.fillMaxSize(),
        scrollBehavior = scrollBehavior,
        topBar = {
            OrbitTopBar(title = stringResource(Res.string.settings_title), size = OrbitTopBarSize.Large, scrollBehavior = scrollBehavior)
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.TopCenter) {
            LazyColumn(Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth(), contentPadding = padding) {
                item(content = { SectionHeader(stringResource(Res.string.section_services)) })
                item {
                    NavigationRow(
                        title = stringResource(Res.string.api_keys),
                        subtitle = stringResource(if (state.redditKeyConfigured) Res.string.api_keys_reddit_set else Res.string.api_keys_reddit_missing),
                        onClick = { state.eventSink(SettingsEvent.OpenApiKeys) },
                    )
                }
                linkHandling?.let { links -> item(content = { LinkHandlingRow(links) }) }
                item(content = { SectionHeader(stringResource(Res.string.section_appearance)) })
                item {
                    ChoiceRow(
                        title = stringResource(Res.string.settings_theme),
                        options = ThemeMode.entries,
                        selected = state.appearance.themeMode,
                        label = { it.label() },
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
                    CommentsThemeRow(state.appearance.commentsTheme) { theme ->
                        state.eventSink(SettingsEvent.UpdateAppearance { it.copy(commentsTheme = theme) })
                    }
                }
                item {
                    ChoiceRow(
                        title = stringResource(Res.string.settings_post_size),
                        options = PostLayout.entries,
                        selected = state.appearance.postLayout,
                        label = { it.label() },
                        onSelect = { state.eventSink(SettingsEvent.SetPostLayout(it)) },
                    )
                }
                feedSettings(state.feed) { state.eventSink(SettingsEvent.UpdateFeed(it)) }
                item(content = { DefaultFeedRow(state.defaultFeed, state.favorites, onSelect = { state.eventSink(SettingsEvent.SetDefaultFeed(it)) }) })
                item(content = { SectionHeader(stringResource(Res.string.section_media)) })
                item {
                    ChoiceRow(
                        title = stringResource(Res.string.settings_autoplay),
                        options = AutoplayMode.entries,
                        selected = state.appearance.autoplayMedia,
                        label = { it.label() },
                        onSelect = { state.eventSink(SettingsEvent.SetAutoplayMedia(it)) },
                    )
                }
                item(content = { SwitchRow(stringResource(Res.string.settings_show_gif_progress), state.appearance.showMediaProgress) { state.eventSink(SettingsEvent.SetShowMediaProgress(it)) } })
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
                item(content = { SectionHeader(stringResource(Res.string.section_gestures)) })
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
                item {
                    SwitchRow(stringResource(Res.string.settings_haptic_feedback), state.appearance.hapticFeedback) { on ->
                        state.eventSink(SettingsEvent.UpdateAppearance { it.copy(hapticFeedback = on) })
                    }
                }
                item(content = { SectionHeader(stringResource(Res.string.section_filters)) })
                item(content = { SwitchRow(stringResource(Res.string.settings_blur_nsfw), state.appearance.blurNsfw) { state.eventSink(SettingsEvent.SetBlurNsfw(it)) } })
                item(content = { SwitchRow(stringResource(Res.string.settings_blur_spoilers), state.appearance.blurSpoilers) { state.eventSink(SettingsEvent.SetBlurSpoilers(it)) } })
                filterSettings(state.feed.filters) { transform -> state.eventSink(SettingsEvent.UpdateFeed { it.copy(filters = transform(it.filters)) }) }
            }
        }
    }
}

/** Apollo's Mark Read / Hiding Posts and Hide Bars on Scroll, plus the per-subreddit post sizes you've set. */
private fun LazyListScope.feedSettings(feed: FeedSettings, update: ((FeedSettings) -> FeedSettings) -> Unit) {
    item(content = { SectionHeader(stringResource(Res.string.section_posts)) })
    item(content = { SwitchRow(stringResource(Res.string.settings_hide_bars_on_scroll), feed.hideBarsOnScroll) { on -> update { it.copy(hideBarsOnScroll = on) } } })
    item(content = { SwitchRow(stringResource(Res.string.settings_upvote_on_save), feed.upvoteOnSave) { on -> update { it.copy(upvoteOnSave = on) } } })
    item(content = { SwitchRow(stringResource(Res.string.settings_mark_read_on_scroll), feed.markReadOnScroll) { on -> update { it.copy(markReadOnScroll = on) } } })
    item(content = { SwitchRow(stringResource(Res.string.settings_show_hide_read_button), feed.showHideReadButton) { on -> update { it.copy(showHideReadButton = on) } } })
    item(content = { SwitchRow(stringResource(Res.string.settings_auto_hide_read), feed.autoHideRead) { on -> update { it.copy(autoHideRead = on) } } })
    item {
        SwitchRow(
            stringResource(Res.string.settings_exclude_subscriptions),
            feed.excludeSubscriptions,
            subtitle = stringResource(Res.string.settings_exclude_subscriptions_summary),
        ) { on -> update { it.copy(excludeSubscriptions = on) } }
    }
    if (feed.layoutByFeed.isNotEmpty()) {
        item {
            val home = stringResource(Res.string.settings_post_size_home)
            NavigationRow(
                title = stringResource(Res.string.settings_reset_post_sizes),
                subtitle = feed.layoutByFeed.entries.sortedBy { it.key }
                    .map { (key, layout) -> stringResource(Res.string.settings_post_size_entry, if (key == "home") home else "r/$key", layout.label()) }
                    .joinToString(),
                onClick = { update { it.copy(layoutByFeed = emptyMap()) } },
            )
        }
    }
}

/** Apollo's Filters & Blocks: keywords hide matching posts everywhere; subreddits drop out of All and Popular. */
private fun LazyListScope.filterSettings(filters: FeedFilters, update: ((FeedFilters) -> FeedFilters) -> Unit) {
    item {
        FilterListEditor(
            title = stringResource(Res.string.settings_filtered_keywords),
            hint = stringResource(Res.string.settings_filtered_keywords_hint),
            items = filters.keywords,
            normalize = FeedFilters::normalizeKeyword,
            onAdd = { word -> update { it.withKeyword(word) } },
            onRemove = { word -> update { it.withoutKeyword(word) } },
        )
    }
    item {
        FilterListEditor(
            title = stringResource(Res.string.settings_filtered_subreddits),
            hint = stringResource(Res.string.settings_filtered_subreddits_hint),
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
    item(content = { SectionHeader(stringResource(Res.string.section_comments)) })
    item(content = { SwitchRow(stringResource(Res.string.settings_show_jump_button), comments.showJumpButton) { on -> update { it.copy(showJumpButton = on) } } })
    if (comments.showJumpButton) {
        item {
            ChoiceRow(stringResource(Res.string.settings_jump_goes_to), JumpMode.entries, comments.jumpMode, { it.label() }) { mode ->
                update { it.copy(jumpMode = mode) }
            }
        }
        item {
            ChoiceRow(stringResource(Res.string.settings_jump_side), JumpHorizontal.entries, comments.jumpHorizontal, { it.label() }) { side ->
                update { it.copy(jumpHorizontal = side) }
            }
        }
        item {
            ChoiceRow(stringResource(Res.string.settings_jump_height), JumpVertical.entries, comments.jumpVertical, { it.label() }) { height ->
                update { it.copy(jumpVertical = height) }
            }
        }
    }
    item(content = { SwitchRow(stringResource(Res.string.settings_highlight_new_comments), comments.highlightNewComments) { on -> update { it.copy(highlightNewComments = on) } } })
    item(content = { SwitchRow(stringResource(Res.string.settings_collapse_children), comments.autoCollapseChildren) { on -> update { it.copy(autoCollapseChildren = on) } } })
    item(content = { SwitchRow(stringResource(Res.string.settings_collapse_automod), comments.collapseAutoModerator) { on -> update { it.copy(collapseAutoModerator = on) } } })
    item(content = { SwitchRow(stringResource(Res.string.settings_collapse_pinned), comments.collapseStickied) { on -> update { it.copy(collapseStickied = on) } } })
}

private val LongSwipeTrigger.labelRes: StringResource
    get() = when (this) {
        LongSwipeTrigger.Short -> Res.string.long_swipe_short
        LongSwipeTrigger.Normal -> Res.string.long_swipe_normal
        LongSwipeTrigger.Far -> Res.string.long_swipe_far
    }
