package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.model.SwipeList
import com.jassycliq.orbit.core.model.SwipeSlot
import com.jassycliq.orbit.core.model.SwipeCommand
import com.jassycliq.orbit.core.model.SwipeLayouts
import com.jassycliq.orbit.data.applock.LockDelay
import com.jassycliq.orbit.data.applock.LockAvailability
import com.jassycliq.orbit.data.settings.LinkOpener
import com.jassycliq.orbit.feature.settings.resources.app_lock_unsupported
import com.jassycliq.orbit.feature.settings.resources.app_lock_not_set_up
import com.jassycliq.orbit.feature.settings.resources.app_lock_switch_summary
import com.jassycliq.orbit.feature.settings.resources.app_lock_switch
import com.jassycliq.orbit.feature.settings.resources.app_lock_require
import com.jassycliq.orbit.feature.settings.resources.blocked_users_row_summary
import com.jassycliq.orbit.feature.settings.resources.blocked_users_row
import com.jassycliq.orbit.feature.settings.resources.settings_restore_swipes_done
import com.jassycliq.orbit.feature.settings.resources.settings_restore_swipes_summary
import com.jassycliq.orbit.feature.settings.resources.settings_restore_swipes
import com.jassycliq.orbit.feature.settings.resources.swipes_other
import com.jassycliq.orbit.feature.settings.resources.settings_collapse_blocked
import com.jassycliq.orbit.feature.settings.resources.settings_open_links_in
import com.jassycliq.orbit.core.designsystem.components.labelRes
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.FeedSortChoice
import com.jassycliq.orbit.data.settings.RowSide
import com.jassycliq.orbit.data.settings.ThumbnailSize
import com.jassycliq.orbit.feature.settings.resources.settings_default_sort
import com.jassycliq.orbit.feature.settings.resources.settings_remember_sort
import com.jassycliq.orbit.feature.settings.resources.settings_remember_sort_summary
import com.jassycliq.orbit.feature.settings.resources.settings_auto_hide_off_in_subreddits
import com.jassycliq.orbit.feature.settings.resources.settings_auto_hide_off_in_subreddits_summary
import com.jassycliq.orbit.feature.settings.resources.settings_compact_thumbnail_size
import com.jassycliq.orbit.feature.settings.resources.settings_compact_thumbnail_side
import com.jassycliq.orbit.feature.settings.resources.settings_compact_self_thumbnails
import com.jassycliq.orbit.feature.settings.resources.settings_compact_self_thumbnails_summary
import com.jassycliq.orbit.feature.settings.resources.settings_compact_vote_buttons
import com.jassycliq.orbit.feature.settings.resources.settings_compact_vote_side
import com.jassycliq.orbit.feature.settings.resources.settings_nsfw_follow_account
import com.jassycliq.orbit.feature.settings.resources.settings_nsfw_follow_account_summary
import com.jassycliq.orbit.core.designsystem.components.label
import com.jassycliq.orbit.core.model.CollapseTapTarget
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommentSortMemory
import com.jassycliq.orbit.feature.settings.resources.settings_default_comment_sort
import com.jassycliq.orbit.feature.settings.resources.settings_ignore_suggested_sort
import com.jassycliq.orbit.feature.settings.resources.settings_ignore_suggested_sort_summary
import com.jassycliq.orbit.feature.settings.resources.settings_remember_comment_sort
import com.jassycliq.orbit.feature.settings.resources.settings_tap_to_collapse
import androidx.compose.runtime.Composable
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.core.model.AutoplayMode
import com.jassycliq.orbit.core.model.UnmuteVideos
import com.jassycliq.orbit.core.model.MediaCacheSize
import com.jassycliq.orbit.feature.settings.resources.settings_media_cache_size
import com.jassycliq.orbit.feature.settings.resources.settings_clear_media_cache
import com.jassycliq.orbit.feature.settings.resources.settings_media_cache_used
import com.jassycliq.orbit.feature.settings.resources.settings_media_cache_measuring
import com.jassycliq.orbit.core.model.CommentsTheme
import com.jassycliq.orbit.core.model.FeedFilters
import com.jassycliq.orbit.core.model.JumpHorizontal
import com.jassycliq.orbit.core.model.JumpMode
import com.jassycliq.orbit.core.model.JumpVertical
import com.jassycliq.orbit.core.model.LongSwipeTrigger
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.data.settings.ThemeMode
import com.jassycliq.orbit.feature.settings.resources.Res
import com.jassycliq.orbit.feature.settings.resources.comments_theme
import com.jassycliq.orbit.feature.settings.resources.default_feed
import com.jassycliq.orbit.feature.settings.resources.default_feed_all
import com.jassycliq.orbit.feature.settings.resources.default_feed_popular
import com.jassycliq.orbit.feature.settings.resources.settings_exclude_subscriptions
import com.jassycliq.orbit.feature.settings.resources.settings_exclude_subscriptions_summary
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
import com.jassycliq.orbit.feature.settings.resources.settings_haptic_feedback
import com.jassycliq.orbit.feature.settings.resources.settings_disable_left_swipes
import com.jassycliq.orbit.feature.settings.resources.settings_disable_left_swipes_summary
import com.jassycliq.orbit.feature.settings.resources.settings_disable_right_swipes
import com.jassycliq.orbit.feature.settings.resources.settings_disable_right_swipes_summary
import com.jassycliq.orbit.feature.settings.resources.settings_disable_nav_gestures
import com.jassycliq.orbit.feature.settings.resources.settings_disable_nav_gestures_summary
import com.jassycliq.orbit.feature.settings.resources.settings_hide_bars_on_scroll
import com.jassycliq.orbit.feature.settings.resources.settings_highlight_new_comments
import com.jassycliq.orbit.feature.settings.resources.settings_jump_goes_to
import com.jassycliq.orbit.feature.settings.resources.settings_jump_height
import com.jassycliq.orbit.feature.settings.resources.settings_jump_side
import com.jassycliq.orbit.feature.settings.resources.settings_links_title
import com.jassycliq.orbit.feature.settings.resources.settings_mark_read_on_scroll
import com.jassycliq.orbit.feature.settings.resources.settings_open_youtube_in_app
import com.jassycliq.orbit.feature.settings.resources.settings_post_size
import com.jassycliq.orbit.feature.settings.resources.settings_post_size_entry
import com.jassycliq.orbit.feature.settings.resources.settings_post_size_home
import com.jassycliq.orbit.feature.settings.resources.settings_reset_post_sizes
import com.jassycliq.orbit.feature.settings.resources.settings_show_gif_progress
import com.jassycliq.orbit.feature.settings.resources.settings_show_hide_read_button
import com.jassycliq.orbit.feature.settings.resources.settings_show_jump_button
import com.jassycliq.orbit.feature.settings.resources.settings_show_controls_when_opened
import com.jassycliq.orbit.feature.settings.resources.settings_unmute_videos
import com.jassycliq.orbit.feature.settings.resources.settings_loop_videos_with_audio
import com.jassycliq.orbit.feature.settings.resources.settings_loop_videos_with_audio_summary
import com.jassycliq.orbit.feature.settings.resources.settings_shared_video_surface
import com.jassycliq.orbit.feature.settings.resources.settings_shared_video_surface_summary
import com.jassycliq.orbit.feature.settings.resources.settings_smart_rotation_lock
import com.jassycliq.orbit.feature.settings.resources.settings_smart_rotation_lock_summary
import com.jassycliq.orbit.feature.settings.resources.settings_theme
import com.jassycliq.orbit.feature.settings.resources.settings_update_available
import com.jassycliq.orbit.feature.settings.resources.settings_update_check
import com.jassycliq.orbit.feature.settings.resources.settings_update_checking
import com.jassycliq.orbit.feature.settings.resources.settings_update_failed
import com.jassycliq.orbit.feature.settings.resources.settings_update_latest
import com.jassycliq.orbit.feature.settings.resources.settings_update_version
import com.jassycliq.orbit.feature.settings.resources.settings_upvote_on_save
import com.jassycliq.orbit.feature.settings.resources.wallpaper_colors
import com.jassycliq.orbit.feature.settings.resources.wallpaper_colors_summary
import com.jassycliq.orbit.feature.settings.screen.SettingsCategory
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * One row of a settings page. [terms] are the words search matches (title, subtitle, option names), already in
 * the user's language, and [content] draws the live row, so a search result works like the row on its page.
 */
class SettingItem(val key: String, val terms: List<String>, val content: @Composable () -> Unit) {
    fun matches(query: String): Boolean = terms.any { it.contains(query, ignoreCase = true) }
}

/** The rows of [category]'s page, grouped the way Apollo's settings are. */
@Composable
fun settingItems(
    category: SettingsCategory,
    values: SettingsValues,
    linkHandling: LinkHandling?,
    onCheckForUpdates: () -> Unit,
    onOpenBlockedUsers: () -> Unit,
    onChange: (SettingsChange) -> Unit,
): List<SettingItem> {
    val appearance = values.appearance
    val comments = values.comments
    val feed = values.feed
    fun editAppearance(transform: (AppearanceSettings) -> AppearanceSettings) =
        onChange(SettingsChange.Appearance(transform))
    fun editComments(transform: (CommentSettings) -> CommentSettings) =
        onChange(SettingsChange.Comments(transform))
    fun editFeed(transform: (FeedSettings) -> FeedSettings) =
        onChange(SettingsChange.Feed(transform))
    return when (category) {
        // Apollo's General › Other.
        SettingsCategory.General -> listOfNotNull(
            linkHandling?.let { links ->
                SettingItem(key = "links", terms = listOf(stringResource(Res.string.settings_links_title)), content = { LinkHandlingRow(links) })
            },
            // Apollo's "Open Links in": an in-app browser tab or the browser app.
            if (values.inAppBrowserAvailable) {
                choiceItem(Res.string.settings_open_links_in, LinkOpener.entries, appearance.openLinksIn, { it.label() }) { opener -> editAppearance { it.copy(openLinksIn = opener) } }
            } else {
                null
            },
            switchItem(Res.string.settings_hide_bars_on_scroll, feed.hideBarsOnScroll) { on -> editFeed { it.copy(hideBarsOnScroll = on) } },
            switchItem(Res.string.settings_haptic_feedback, appearance.hapticFeedback) { on -> editAppearance { it.copy(hapticFeedback = on) } },
            values.updates?.let { updateCheckItem(it, onCheckForUpdates) },
        )
        SettingsCategory.Appearance -> listOfNotNull(
            choiceItem(Res.string.settings_theme, ThemeMode.entries, appearance.themeMode, { it.label() }) { mode -> editAppearance { it.copy(themeMode = mode) } },
            if (values.dynamicColorAvailable) {
                switchItem(Res.string.wallpaper_colors, appearance.dynamicColor, Res.string.wallpaper_colors_summary) { on -> editAppearance { it.copy(dynamicColor = on) } }
            } else {
                null
            },
            if (appearance.themeMode != ThemeMode.Light) {
                switchItem(Res.string.pure_black, appearance.pureBlack, Res.string.pure_black_summary) { on -> editAppearance { it.copy(pureBlack = on) } }
            } else {
                null
            },
            commentsThemeItem(appearance.commentsTheme) { theme -> editAppearance { it.copy(commentsTheme = theme) } },
            choiceItem(Res.string.settings_post_size, PostLayout.entries, appearance.postLayout, { it.label() }) { layout -> editAppearance { it.copy(postLayout = layout) } },
            // Apollo's Appearance › Compact Posts.
            choiceItem(Res.string.settings_compact_thumbnail_size, ThumbnailSize.entries, appearance.compactThumbnailSize, { it.label() }) { size ->
                editAppearance { it.copy(compactThumbnailSize = size) }
            },
            choiceItem(Res.string.settings_compact_thumbnail_side, RowSide.entries, appearance.compactThumbnailSide, { it.label() }) { side ->
                editAppearance { it.copy(compactThumbnailSide = side) }
            },
            switchItem(Res.string.settings_compact_self_thumbnails, appearance.compactSelfThumbnails, Res.string.settings_compact_self_thumbnails_summary) { on ->
                editAppearance { it.copy(compactSelfThumbnails = on) }
            },
            switchItem(Res.string.settings_compact_vote_buttons, appearance.compactVoteButtons) { on -> editAppearance { it.copy(compactVoteButtons = on) } },
            if (appearance.compactVoteButtons) {
                choiceItem(Res.string.settings_compact_vote_side, RowSide.entries, appearance.compactVoteSide, { it.label() }) { side ->
                    editAppearance { it.copy(compactVoteSide = side) }
                }
            } else {
                null
            },
            if (feed.layoutByFeed.isNotEmpty()) {
                val home = stringResource(Res.string.settings_post_size_home)
                val title = stringResource(Res.string.settings_reset_post_sizes)
                val subtitle = feed.layoutByFeed.entries.sortedBy { it.key }
                    .map { (key, layout) -> stringResource(Res.string.settings_post_size_entry, if (key == "home") home else "r/$key", layout.label()) }
                    .joinToString()
                SettingItem(
                    key = "reset_post_sizes",
                    terms = listOf(title, subtitle),
                    content = { NavigationRow(title = title, subtitle = subtitle, onClick = { editFeed { it.copy(layoutByFeed = emptyMap()) } }) },
                )
            } else {
                null
            },
        )
        // Apollo's General › Posts and Mark Read / Hiding Posts.
        SettingsCategory.Posts -> listOfNotNull(
            defaultFeedItem(values) { onChange(SettingsChange.SetDefaultFeed(it)) },
            sheetChoiceItem(Res.string.settings_default_sort, FeedSort.entries, feed.defaultSort.sort, { stringResource(it.labelRes) }) { sort ->
                editFeed { it.copy(defaultSort = FeedSortChoice(sort)) }
            },
            switchItem(Res.string.settings_remember_sort, feed.rememberSubredditSort, Res.string.settings_remember_sort_summary) { on ->
                editFeed { it.copy(rememberSubredditSort = on) }
            },
            switchItem(Res.string.settings_upvote_on_save, feed.upvoteOnSave) { on -> editFeed { it.copy(upvoteOnSave = on) } },
            switchItem(Res.string.settings_mark_read_on_scroll, feed.markReadOnScroll) { on -> editFeed { it.copy(markReadOnScroll = on) } },
            switchItem(Res.string.settings_show_hide_read_button, feed.showHideReadButton) { on -> editFeed { it.copy(showHideReadButton = on) } },
            switchItem(Res.string.settings_auto_hide_read, feed.autoHideRead) { on -> editFeed { it.copy(autoHideRead = on) } },
            if (feed.autoHideRead) {
                switchItem(Res.string.settings_auto_hide_off_in_subreddits, feed.autoHideReadOffInSubreddits, Res.string.settings_auto_hide_off_in_subreddits_summary) { on ->
                    editFeed { it.copy(autoHideReadOffInSubreddits = on) }
                }
            } else {
                null
            },
            switchItem(Res.string.settings_exclude_subscriptions, feed.excludeSubscriptions, Res.string.settings_exclude_subscriptions_summary) { on ->
                editFeed { it.copy(excludeSubscriptions = on) }
            },
        )
        // Apollo's General › Comments: the jump button, new-comment highlighting and auto-collapse.
        SettingsCategory.Comments -> buildList {
            add(switchItem(Res.string.settings_show_jump_button, comments.showJumpButton) { on -> editComments { it.copy(showJumpButton = on) } })
            if (comments.showJumpButton) {
                add(choiceItem(Res.string.settings_jump_goes_to, JumpMode.entries, comments.jumpMode, { it.label() }) { mode -> editComments { it.copy(jumpMode = mode) } })
                add(choiceItem(Res.string.settings_jump_side, JumpHorizontal.entries, comments.jumpHorizontal, { it.label() }) { side -> editComments { it.copy(jumpHorizontal = side) } })
                add(choiceItem(Res.string.settings_jump_height, JumpVertical.entries, comments.jumpVertical, { it.label() }) { height -> editComments { it.copy(jumpVertical = height) } })
            }
            add(switchItem(Res.string.settings_highlight_new_comments, comments.highlightNewComments) { on -> editComments { it.copy(highlightNewComments = on) } })
            add(switchItem(Res.string.settings_collapse_children, comments.autoCollapseChildren) { on -> editComments { it.copy(autoCollapseChildren = on) } })
            add(switchItem(Res.string.settings_collapse_automod, comments.collapseAutoModerator) { on -> editComments { it.copy(collapseAutoModerator = on) } })
            add(switchItem(Res.string.settings_collapse_pinned, comments.collapseStickied) { on -> editComments { it.copy(collapseStickied = on) } })
            add(switchItem(Res.string.settings_collapse_blocked, comments.collapseBlockedUsers) { on -> editComments { it.copy(collapseBlockedUsers = on) } })
            // Apollo's comment sort settings: default, suggested sorts, and what to remember when you pick one.
            add(sheetChoiceItem(Res.string.settings_default_comment_sort, CommentSort.entries - CommentSort.Live, comments.defaultSort, { it.label() }) { sort -> editComments { it.copy(defaultSort = sort) } })
            add(switchItem(Res.string.settings_ignore_suggested_sort, comments.ignoreSuggestedSort, subtitle = Res.string.settings_ignore_suggested_sort_summary) { on -> editComments { it.copy(ignoreSuggestedSort = on) } })
            add(choiceItem(Res.string.settings_remember_comment_sort, CommentSortMemory.entries, comments.sortMemory, { it.label() }) { memory -> editComments { it.copy(sortMemory = memory) } })
            add(choiceItem(Res.string.settings_tap_to_collapse, CollapseTapTarget.entries, comments.collapseTapTarget, { it.label() }) { target -> editComments { it.copy(collapseTapTarget = target) } })
        }
        // Apollo's General › Media.
        SettingsCategory.Media -> listOf(
            choiceItem(Res.string.settings_autoplay, AutoplayMode.entries, appearance.autoplayMedia, { it.label() }) { mode -> editAppearance { it.copy(autoplayMedia = mode) } },
            switchItem(Res.string.settings_show_gif_progress, appearance.showMediaProgress) { on -> editAppearance { it.copy(showMediaProgress = on) } },
            switchItem(Res.string.settings_show_controls_when_opened, appearance.showControlsWhenOpened) { on -> editAppearance { it.copy(showControlsWhenOpened = on) } },
            choiceItem(Res.string.settings_unmute_videos, UnmuteVideos.entries, appearance.unmuteVideos, { it.label() }) { mode -> editAppearance { it.copy(unmuteVideos = mode) } },
            switchItem(Res.string.settings_loop_videos_with_audio, appearance.loopVideosWithAudio, Res.string.settings_loop_videos_with_audio_summary) { on ->
                editAppearance { it.copy(loopVideosWithAudio = on) }
            },
            switchItem(Res.string.settings_open_youtube_in_app, appearance.openYouTubeInApp) { on -> editAppearance { it.copy(openYouTubeInApp = on) } },
            switchItem(Res.string.settings_smart_rotation_lock, appearance.smartRotationLock, Res.string.settings_smart_rotation_lock_summary) { on ->
                editAppearance { it.copy(smartRotationLock = on) }
            },
            // Off until it's proven on real phones; then it becomes the only way and this switch goes.
            switchItem(Res.string.settings_shared_video_surface, appearance.sharedVideoSurface, Res.string.settings_shared_video_surface_summary) { on ->
                editAppearance { it.copy(sharedVideoSurface = on) }
            },
            // One cache for pictures, GIFs and videos everywhere in the app; the least recently used go first.
            sheetChoiceItem(Res.string.settings_media_cache_size, MediaCacheSize.entries, appearance.mediaCacheSize, { byteSizeLabel(it.bytes) }) { size ->
                editAppearance { it.copy(mediaCacheSize = size) }
            },
            clearMediaCacheItem(values.mediaCacheUsedBytes, appearance.mediaCacheSize) { onChange(SettingsChange.ClearMediaCache) },
        )
        // Apollo's Gestures: each list's four swipe slots, then Other.
        SettingsCategory.Gestures -> buildList {
            SwipeList.entries.forEach { list ->
                add(headerItem("swipes_${list.name}", list.title()))
                SwipeSlot.entries.forEach { slot ->
                    add(swipeSlotItem(list, slot, appearance.swipes[list][slot]) { command -> editAppearance { it.copy(swipes = it.swipes.with(list, slot, command)) } })
                }
            }
            add(headerItem("swipes_other", stringResource(Res.string.swipes_other)))
            add(restoreSwipesItem(isDefault = appearance.swipes.isDefault) { editAppearance { it.copy(swipes = SwipeLayouts.Default) } })
            add(
                choiceItem(Res.string.long_swipe_trigger, LongSwipeTrigger.entries, appearance.longSwipeTrigger, { stringResource(it.labelRes) }) { trigger ->
                    editAppearance { it.copy(longSwipeTrigger = trigger) }
                },
            )
            add(
                switchItem(Res.string.settings_disable_left_swipes, appearance.disableLeftSwipes, Res.string.settings_disable_left_swipes_summary) { on ->
                    editAppearance { it.copy(disableLeftSwipes = on) }
                },
            )
            add(
                switchItem(Res.string.settings_disable_right_swipes, appearance.disableRightSwipes, Res.string.settings_disable_right_swipes_summary) { on ->
                    editAppearance { it.copy(disableRightSwipes = on) }
                },
            )
            add(
                switchItem(Res.string.settings_disable_nav_gestures, appearance.disableNavigationGestures, Res.string.settings_disable_nav_gestures_summary) { on ->
                    editAppearance { it.copy(disableNavigationGestures = on) }
                },
            )
        }
        // Apollo's Filters & Blocks: keywords hide matching posts everywhere; subreddits drop out of All and Popular.
        SettingsCategory.Filters -> {
            fun filters(transform: (FeedFilters) -> FeedFilters) = editFeed { it.copy(filters = transform(it.filters)) }
            listOfNotNull(
                switchItem(Res.string.settings_blur_nsfw, appearance.blurNsfw) { on -> editAppearance { it.copy(blurNsfw = on) } },
                switchItem(Res.string.settings_nsfw_follow_account, appearance.nsfwBlurFollowsAccount, Res.string.settings_nsfw_follow_account_summary) { on ->
                    editAppearance { it.copy(nsfwBlurFollowsAccount = on) }
                },
                switchItem(Res.string.settings_blur_spoilers, appearance.blurSpoilers) { on -> editAppearance { it.copy(blurSpoilers = on) } },
                filterItem(Res.string.settings_filtered_keywords, Res.string.settings_filtered_keywords_hint) { title, hint ->
                    FilterListEditor(
                        title = title,
                        hint = hint,
                        items = feed.filters.keywords,
                        normalize = FeedFilters::normalizeKeyword,
                        onAdd = { word -> filters { it.withKeyword(word) } },
                        onRemove = { word -> filters { it.withoutKeyword(word) } },
                    )
                },
                filterItem(Res.string.settings_filtered_subreddits, Res.string.settings_filtered_subreddits_hint) { title, hint ->
                    FilterListEditor(
                        title = title,
                        hint = hint,
                        items = feed.filters.subreddits,
                        normalize = FeedFilters::normalizeSubreddit,
                        label = { "r/$it" },
                        onAdd = { name -> filters { it.withSubreddit(name) } },
                        onRemove = { name -> filters { it.withoutSubreddit(name) } },
                    )
                },
                // Apollo's Blocked Users: the source's own block list, so it follows the account everywhere.
                if (values.hasBlockedUsersList) navigationItem(Res.string.blocked_users_row, Res.string.blocked_users_row_summary, onOpenBlockedUsers) else null,
            )
        }
        // Apollo's Passcode, with the phone's own unlock instead of a passcode.
        SettingsCategory.AppLock -> listOfNotNull(
            appLockItem(values) { on -> onChange(SettingsChange.AppLockEnabled(on)) },
            if (values.appLock.enabled) {
                sheetChoiceItem(Res.string.app_lock_require, LockDelay.entries, values.appLock.requireAfter, { it.label() }) { delay -> onChange(SettingsChange.AppLockDelay(delay)) }
            } else {
                null
            },
        )
    }
}

/** A heading inside a page. Search never matches it on its own. */
private fun headerItem(key: String, title: String): SettingItem = SettingItem(key = key, terms = emptyList(), content = { SectionHeader(title) })

/** One swipe slot of [list]: which command it runs, picked from the ones that list offers. */
@Composable
private fun swipeSlotItem(list: SwipeList, slot: SwipeSlot, selected: SwipeCommand, onSelect: (SwipeCommand) -> Unit): SettingItem {
    val title = slot.label()
    val labels = list.options.associateWith { it.label() }
    return SettingItem(
        key = "swipe_${list.name}_${slot.name}",
        terms = listOf(list.title(), title) + labels.values,
        content = { SheetChoiceRow(title, list.options, selected, { labels.getValue(it) }, onSelect = onSelect) },
    )
}

@Composable
private fun restoreSwipesItem(isDefault: Boolean, onRestore: () -> Unit): SettingItem {
    val title = stringResource(Res.string.settings_restore_swipes)
    val subtitle = stringResource(if (isDefault) Res.string.settings_restore_swipes_done else Res.string.settings_restore_swipes_summary)
    return SettingItem(
        key = "restore_swipes",
        terms = listOf(title),
        content = { ActionRow(title = title, subtitle = subtitle, enabled = !isDefault, onClick = onRestore) },
    )
}

/** Clear media cache, with how much it holds of the chosen size. Dimmed while it's empty. */
@Composable
private fun clearMediaCacheItem(usedBytes: Long?, size: MediaCacheSize, onClear: () -> Unit): SettingItem {
    val title = stringResource(Res.string.settings_clear_media_cache)
    val subtitle = usedBytes?.let { stringResource(Res.string.settings_media_cache_used, byteSizeLabel(it), byteSizeLabel(size.bytes)) }
        ?: stringResource(Res.string.settings_media_cache_measuring)
    return SettingItem(
        key = Res.string.settings_clear_media_cache.key,
        terms = listOf(title, subtitle),
        content = { ActionRow(title = title, subtitle = subtitle, enabled = usedBytes != 0L, onClick = onClear) },
    )
}

@Composable
private fun navigationItem(title: StringResource, subtitle: StringResource, onClick: () -> Unit): SettingItem {
    val titleText = stringResource(title)
    val subtitleText = stringResource(subtitle)
    return SettingItem(key = title.key, terms = listOf(titleText, subtitleText), content = { NavigationRow(titleText, subtitleText, onClick = onClick) })
}

/** The lock switch, or why it can't be turned on here. A lock that's on can always be turned off. */
@Composable
private fun appLockItem(values: SettingsValues, onChange: (Boolean) -> Unit): SettingItem {
    val title = stringResource(Res.string.app_lock_switch)
    val usable = values.appLock.enabled || values.appLockAvailability == LockAvailability.Available
    val subtitle = stringResource(
        when {
            usable -> Res.string.app_lock_switch_summary
            values.appLockAvailability == LockAvailability.NotSetUp -> Res.string.app_lock_not_set_up
            else -> Res.string.app_lock_unsupported
        },
    )
    return SettingItem(
        key = Res.string.app_lock_switch.key,
        terms = listOf(title, subtitle),
        content = {
            if (usable) {
                SwitchRow(title, values.appLock.enabled, subtitle = subtitle, onChange = onChange)
            } else {
                ActionRow(title = title, subtitle = subtitle, enabled = false, onClick = {})
            }
        },
    )
}

/** Check for updates: the subtitle shows this build's version, then what the last tap found. */
@Composable
private fun updateCheckItem(status: UpdateCheckStatus, onCheck: () -> Unit): SettingItem {
    val title = stringResource(Res.string.settings_update_check)
    val subtitle = when (status.progress) {
        UpdateCheckProgress.NotChecked -> stringResource(Res.string.settings_update_version, status.version)
        UpdateCheckProgress.Checking -> stringResource(Res.string.settings_update_checking)
        UpdateCheckProgress.UpToDate -> stringResource(Res.string.settings_update_latest, status.version)
        UpdateCheckProgress.Available -> stringResource(Res.string.settings_update_available)
        UpdateCheckProgress.Failed -> stringResource(Res.string.settings_update_failed)
    }
    return SettingItem(
        key = "check_for_updates",
        terms = listOf(title, subtitle),
        content = { UpdateCheckRow(title, subtitle, checking = status.progress == UpdateCheckProgress.Checking, onClick = onCheck) },
    )
}

@Composable
private fun switchItem(title: StringResource, checked: Boolean, subtitle: StringResource? = null, onChange: (Boolean) -> Unit): SettingItem {
    val titleText = stringResource(title)
    val subtitleText = subtitle?.let { stringResource(it) }
    return SettingItem(
        key = title.key,
        terms = listOfNotNull(titleText, subtitleText),
        content = { SwitchRow(titleText, checked, subtitle = subtitleText, onChange = onChange) },
    )
}

@Composable
private fun <T> choiceItem(title: StringResource, options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit): SettingItem {
    val titleText = stringResource(title)
    val labels = options.associateWith { label(it) }
    return SettingItem(
        key = title.key,
        terms = listOf(titleText) + labels.values,
        content = { ChoiceRow(titleText, options, selected, { labels.getValue(it) }, onSelect = onSelect) },
    )
}

@Composable
private fun <T> sheetChoiceItem(title: StringResource, options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit): SettingItem {
    val titleText = stringResource(title)
    val labels = options.associateWith { label(it) }
    return SettingItem(
        key = title.key,
        terms = listOf(titleText) + labels.values,
        content = { SheetChoiceRow(titleText, options, selected, { labels.getValue(it) }, onSelect = onSelect) },
    )
}

@Composable
private fun defaultFeedItem(values: SettingsValues, onSelect: (DefaultFeed) -> Unit): SettingItem = SettingItem(
    key = Res.string.default_feed.key,
    terms = listOf(stringResource(Res.string.default_feed), stringResource(Res.string.default_feed_popular), stringResource(Res.string.default_feed_all)),
    content = { DefaultFeedRow(values.defaultFeed, values.favorites, onSelect = onSelect) },
)

@Composable
private fun commentsThemeItem(selected: CommentsTheme, onSelect: (CommentsTheme) -> Unit): SettingItem = SettingItem(
    key = Res.string.comments_theme.key,
    terms = listOf(stringResource(Res.string.comments_theme)) + CommentsTheme.entries.map { it.label() },
    content = { CommentsThemeRow(selected, onSelect = onSelect) },
)

@Composable
private fun filterItem(title: StringResource, hint: StringResource, content: @Composable (title: String, hint: String) -> Unit): SettingItem {
    val titleText = stringResource(title)
    val hintText = stringResource(hint)
    return SettingItem(key = title.key, terms = listOf(titleText, hintText), content = { content(titleText, hintText) })
}

private val LongSwipeTrigger.labelRes: StringResource
    get() = when (this) {
        LongSwipeTrigger.Short -> Res.string.long_swipe_short
        LongSwipeTrigger.Normal -> Res.string.long_swipe_normal
        LongSwipeTrigger.Far -> Res.string.long_swipe_far
    }
