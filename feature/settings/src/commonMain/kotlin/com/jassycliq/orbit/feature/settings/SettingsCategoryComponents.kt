package com.jassycliq.orbit.feature.settings

import androidx.compose.foundation.lazy.LazyListScope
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
import com.jassycliq.orbit.feature.settings.resources.long_swipe_far
import com.jassycliq.orbit.feature.settings.resources.long_swipe_normal
import com.jassycliq.orbit.feature.settings.resources.long_swipe_short
import com.jassycliq.orbit.feature.settings.resources.long_swipe_trigger
import com.jassycliq.orbit.feature.settings.resources.pure_black
import com.jassycliq.orbit.feature.settings.resources.pure_black_summary
import com.jassycliq.orbit.feature.settings.resources.settings_auto_hide_read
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
import com.jassycliq.orbit.feature.settings.resources.wallpaper_colors
import com.jassycliq.orbit.feature.settings.resources.wallpaper_colors_summary
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// The rows of each category page, grouped the way Apollo's settings are.

/** Apollo's General › Other: whether Reddit links open here, and hiding the bars on scroll. */
internal fun LazyListScope.generalSettings(state: SettingsCategoryState, linkHandling: LinkHandling?) {
    linkHandling?.let { links -> item(content = { LinkHandlingRow(links) }) }
    item {
        SwitchRow(stringResource(Res.string.settings_hide_bars_on_scroll), state.feed.hideBarsOnScroll) { on ->
            state.eventSink(SettingsCategoryEvent.UpdateFeed { it.copy(hideBarsOnScroll = on) })
        }
    }
}

/** Theme, wallpaper colors, pure black, comment depth colors, and the default and per-subreddit post sizes. */
internal fun LazyListScope.appearanceSettings(state: SettingsCategoryState) {
    item {
        ChoiceRow(
            title = stringResource(Res.string.settings_theme),
            options = ThemeMode.entries,
            selected = state.appearance.themeMode,
            label = { it.label() },
            onSelect = { state.eventSink(SettingsCategoryEvent.SetTheme(it)) },
        )
    }
    if (state.dynamicColorAvailable) {
        item {
            SwitchRow(
                title = stringResource(Res.string.wallpaper_colors),
                subtitle = stringResource(Res.string.wallpaper_colors_summary),
                checked = state.appearance.dynamicColor,
            ) { state.eventSink(SettingsCategoryEvent.SetDynamicColor(it)) }
        }
    }
    if (state.appearance.themeMode != ThemeMode.Light) {
        item {
            SwitchRow(
                title = stringResource(Res.string.pure_black),
                subtitle = stringResource(Res.string.pure_black_summary),
                checked = state.appearance.pureBlack,
            ) { state.eventSink(SettingsCategoryEvent.SetPureBlack(it)) }
        }
    }
    item {
        CommentsThemeRow(state.appearance.commentsTheme) { theme ->
            state.eventSink(SettingsCategoryEvent.UpdateAppearance { it.copy(commentsTheme = theme) })
        }
    }
    item {
        ChoiceRow(
            title = stringResource(Res.string.settings_post_size),
            options = PostLayout.entries,
            selected = state.appearance.postLayout,
            label = { it.label() },
            onSelect = { state.eventSink(SettingsCategoryEvent.SetPostLayout(it)) },
        )
    }
    val feed = state.feed
    if (feed.layoutByFeed.isNotEmpty()) {
        item {
            val home = stringResource(Res.string.settings_post_size_home)
            NavigationRow(
                title = stringResource(Res.string.settings_reset_post_sizes),
                subtitle = feed.layoutByFeed.entries.sortedBy { it.key }
                    .map { (key, layout) -> stringResource(Res.string.settings_post_size_entry, if (key == "home") home else "r/$key", layout.label()) }
                    .joinToString(),
                onClick = { state.eventSink(SettingsCategoryEvent.UpdateFeed { it.copy(layoutByFeed = emptyMap()) }) },
            )
        }
    }
}

/** Apollo's Mark Read / Hiding Posts. */
internal fun LazyListScope.postSettings(feed: FeedSettings, update: ((FeedSettings) -> FeedSettings) -> Unit) {
    item(content = { SwitchRow(stringResource(Res.string.settings_mark_read_on_scroll), feed.markReadOnScroll) { on -> update { it.copy(markReadOnScroll = on) } } })
    item(content = { SwitchRow(stringResource(Res.string.settings_show_hide_read_button), feed.showHideReadButton) { on -> update { it.copy(showHideReadButton = on) } } })
    item(content = { SwitchRow(stringResource(Res.string.settings_auto_hide_read), feed.autoHideRead) { on -> update { it.copy(autoHideRead = on) } } })
}

/** Apollo's General › Comments: the jump button, new-comment highlighting and auto-collapse. */
internal fun LazyListScope.commentSettings(comments: CommentSettings, update: ((CommentSettings) -> CommentSettings) -> Unit) {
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

/** Apollo's General › Media: autoplay, GIF progress, the YouTube handoff and Smart Rotation Lock. */
internal fun LazyListScope.mediaSettings(state: SettingsCategoryState) {
    item {
        ChoiceRow(
            title = stringResource(Res.string.settings_autoplay),
            options = AutoplayMode.entries,
            selected = state.appearance.autoplayMedia,
            label = { it.label() },
            onSelect = { state.eventSink(SettingsCategoryEvent.SetAutoplayMedia(it)) },
        )
    }
    item(content = { SwitchRow(stringResource(Res.string.settings_show_gif_progress), state.appearance.showMediaProgress) { state.eventSink(SettingsCategoryEvent.SetShowMediaProgress(it)) } })
    item {
        SwitchRow(stringResource(Res.string.settings_open_youtube_in_app), state.appearance.openYouTubeInApp) { on ->
            state.eventSink(SettingsCategoryEvent.UpdateAppearance { it.copy(openYouTubeInApp = on) })
        }
    }
    item {
        SwitchRow(
            stringResource(Res.string.settings_smart_rotation_lock),
            state.appearance.smartRotationLock,
            subtitle = stringResource(Res.string.settings_smart_rotation_lock_summary),
        ) { on ->
            state.eventSink(SettingsCategoryEvent.UpdateAppearance { it.copy(smartRotationLock = on) })
        }
    }
}

/** Apollo's Gestures › Other. */
internal fun LazyListScope.gestureSettings(state: SettingsCategoryState) {
    item {
        val labels = LongSwipeTrigger.entries.associateWith { stringResource(it.labelRes) }
        ChoiceRow(
            title = stringResource(Res.string.long_swipe_trigger),
            options = LongSwipeTrigger.entries,
            selected = state.appearance.longSwipeTrigger,
            label = { labels.getValue(it) },
            onSelect = { state.eventSink(SettingsCategoryEvent.SetLongSwipeTrigger(it)) },
        )
    }
}

/** Apollo's Filters & Blocks: keywords hide matching posts everywhere; subreddits drop out of All and Popular. */
internal fun LazyListScope.filterSettings(state: SettingsCategoryState) {
    item(content = { SwitchRow(stringResource(Res.string.settings_blur_nsfw), state.appearance.blurNsfw) { state.eventSink(SettingsCategoryEvent.SetBlurNsfw(it)) } })
    item(content = { SwitchRow(stringResource(Res.string.settings_blur_spoilers), state.appearance.blurSpoilers) { state.eventSink(SettingsCategoryEvent.SetBlurSpoilers(it)) } })
    val filters = state.feed.filters
    val update: ((FeedFilters) -> FeedFilters) -> Unit = { transform ->
        state.eventSink(SettingsCategoryEvent.UpdateFeed { it.copy(filters = transform(it.filters)) })
    }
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

private val LongSwipeTrigger.labelRes: StringResource
    get() = when (this) {
        LongSwipeTrigger.Short -> Res.string.long_swipe_short
        LongSwipeTrigger.Normal -> Res.string.long_swipe_normal
        LongSwipeTrigger.Far -> Res.string.long_swipe_far
    }
