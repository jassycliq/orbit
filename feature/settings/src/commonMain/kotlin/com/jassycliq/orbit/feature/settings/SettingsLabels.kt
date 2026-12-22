package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.model.FoldAnimation
import com.jassycliq.orbit.feature.settings.resources.fold_animation_slide_open
import com.jassycliq.orbit.feature.settings.resources.fold_animation_settle_in
import com.jassycliq.orbit.feature.settings.resources.fold_animation_book
import com.jassycliq.orbit.feature.settings.resources.fold_animation_none
import com.jassycliq.orbit.core.model.ByteSize
import com.jassycliq.orbit.feature.settings.resources.byte_size_gb
import com.jassycliq.orbit.feature.settings.resources.byte_size_mb
import com.jassycliq.orbit.feature.settings.resources.swipe_none
import com.jassycliq.orbit.feature.settings.resources.swipe_trailing_long
import com.jassycliq.orbit.feature.settings.resources.swipe_trailing_short
import com.jassycliq.orbit.feature.settings.resources.swipe_leading_long
import com.jassycliq.orbit.feature.settings.resources.swipe_leading_short
import com.jassycliq.orbit.feature.settings.resources.swipes_profile_comments
import com.jassycliq.orbit.feature.settings.resources.swipes_profile_posts
import com.jassycliq.orbit.feature.settings.resources.swipes_inbox
import com.jassycliq.orbit.feature.settings.resources.swipes_comments
import com.jassycliq.orbit.feature.settings.resources.swipes_posts
import com.jassycliq.orbit.feature.settings.resources.link_opener_browser
import com.jassycliq.orbit.feature.settings.resources.link_opener_in_app
import com.jassycliq.orbit.feature.settings.resources.lock_delay_one_hour
import com.jassycliq.orbit.feature.settings.resources.lock_delay_fifteen_minutes
import com.jassycliq.orbit.feature.settings.resources.lock_delay_five_minutes
import com.jassycliq.orbit.feature.settings.resources.lock_delay_one_minute
import com.jassycliq.orbit.feature.settings.resources.lock_delay_immediately
import com.jassycliq.orbit.feature.settings.resources.settings_app_lock_summary
import com.jassycliq.orbit.feature.settings.resources.section_app_lock
import com.jassycliq.orbit.data.applock.LockDelay
import com.jassycliq.orbit.data.settings.LinkOpener
import com.jassycliq.orbit.core.model.SwipeList
import com.jassycliq.orbit.core.model.SwipeSlot
import com.jassycliq.orbit.core.model.SwipeCommand
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_upvote
import com.jassycliq.orbit.core.designsystem.resources.action_downvote
import com.jassycliq.orbit.core.designsystem.resources.action_save
import com.jassycliq.orbit.core.designsystem.resources.action_reply
import com.jassycliq.orbit.core.designsystem.resources.action_hide
import com.jassycliq.orbit.core.designsystem.resources.action_collapse_thread
import com.jassycliq.orbit.core.designsystem.resources.action_mark_read
import com.jassycliq.orbit.core.model.CollapseTapTarget
import com.jassycliq.orbit.core.model.CommentSortMemory
import com.jassycliq.orbit.feature.settings.resources.sort_memory_off
import com.jassycliq.orbit.feature.settings.resources.sort_memory_post
import com.jassycliq.orbit.feature.settings.resources.sort_memory_subreddit
import com.jassycliq.orbit.feature.settings.resources.tap_collapse_body
import com.jassycliq.orbit.feature.settings.resources.tap_collapse_both
import com.jassycliq.orbit.feature.settings.resources.tap_collapse_header
import com.jassycliq.orbit.feature.settings.resources.tap_collapse_off
import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.model.AutoplayMode
import com.jassycliq.orbit.core.model.UnmuteVideos
import com.jassycliq.orbit.core.model.CommentsTheme
import com.jassycliq.orbit.core.model.JumpHorizontal
import com.jassycliq.orbit.core.model.JumpMode
import com.jassycliq.orbit.core.model.JumpVertical
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.data.settings.RowSide
import com.jassycliq.orbit.data.settings.ThumbnailSize
import com.jassycliq.orbit.feature.settings.resources.row_side_left
import com.jassycliq.orbit.feature.settings.resources.row_side_right
import com.jassycliq.orbit.feature.settings.resources.thumbnail_large
import com.jassycliq.orbit.feature.settings.resources.thumbnail_small
import com.jassycliq.orbit.data.settings.ThemeMode
import com.jassycliq.orbit.feature.settings.resources.Res
import com.jassycliq.orbit.feature.settings.resources.autoplay_always
import com.jassycliq.orbit.feature.settings.resources.autoplay_never
import com.jassycliq.orbit.feature.settings.resources.unmute_videos_never
import com.jassycliq.orbit.feature.settings.resources.unmute_videos_remember
import com.jassycliq.orbit.feature.settings.resources.unmute_videos_always
import com.jassycliq.orbit.feature.settings.resources.autoplay_wifi_only
import com.jassycliq.orbit.feature.settings.resources.comments_theme_ocean
import com.jassycliq.orbit.feature.settings.resources.comments_theme_spectrum
import com.jassycliq.orbit.feature.settings.resources.jump_bottom
import com.jassycliq.orbit.feature.settings.resources.jump_center
import com.jassycliq.orbit.feature.settings.resources.jump_left
import com.jassycliq.orbit.feature.settings.resources.jump_middle
import com.jassycliq.orbit.feature.settings.resources.jump_mode_new_comments
import com.jassycliq.orbit.feature.settings.resources.jump_mode_threads
import com.jassycliq.orbit.feature.settings.resources.jump_right
import com.jassycliq.orbit.feature.settings.resources.jump_top
import com.jassycliq.orbit.feature.settings.resources.post_layout_compact
import com.jassycliq.orbit.feature.settings.resources.post_layout_large
import com.jassycliq.orbit.feature.settings.resources.theme_dark
import com.jassycliq.orbit.feature.settings.resources.theme_light
import com.jassycliq.orbit.feature.settings.resources.theme_system
import com.jassycliq.orbit.feature.settings.resources.section_appearance
import com.jassycliq.orbit.feature.settings.resources.section_comments
import com.jassycliq.orbit.feature.settings.resources.section_filters
import com.jassycliq.orbit.feature.settings.resources.section_general
import com.jassycliq.orbit.feature.settings.resources.section_gestures
import com.jassycliq.orbit.feature.settings.resources.section_media
import com.jassycliq.orbit.feature.settings.resources.section_posts
import com.jassycliq.orbit.feature.settings.resources.settings_appearance_summary
import com.jassycliq.orbit.feature.settings.resources.settings_comments_summary
import com.jassycliq.orbit.feature.settings.resources.settings_filters_summary
import com.jassycliq.orbit.feature.settings.resources.settings_general_summary
import com.jassycliq.orbit.feature.settings.resources.settings_gestures_summary
import com.jassycliq.orbit.feature.settings.resources.settings_media_summary
import com.jassycliq.orbit.feature.settings.resources.settings_posts_summary
import com.jassycliq.orbit.feature.settings.screen.SettingsCategory
import org.jetbrains.compose.resources.stringResource

// Display names for the setting enums. The enums live in :core:model and :data:settings:api, which
// carry no UI text.

@Composable
fun ThemeMode.label(): String = stringResource(
    when (this) {
        ThemeMode.System -> Res.string.theme_system
        ThemeMode.Light -> Res.string.theme_light
        ThemeMode.Dark -> Res.string.theme_dark
    },
)

@Composable
fun PostLayout.label(): String = stringResource(
    when (this) {
        PostLayout.Large -> Res.string.post_layout_large
        PostLayout.Compact -> Res.string.post_layout_compact
    },
)

@Composable
fun ThumbnailSize.label(): String = stringResource(
    when (this) {
        ThumbnailSize.Small -> Res.string.thumbnail_small
        ThumbnailSize.Large -> Res.string.thumbnail_large
    },
)

@Composable
fun RowSide.label(): String = stringResource(
    when (this) {
        RowSide.Left -> Res.string.row_side_left
        RowSide.Right -> Res.string.row_side_right
    },
)

@Composable
fun AutoplayMode.label(): String = stringResource(
    when (this) {
        AutoplayMode.Always -> Res.string.autoplay_always
        AutoplayMode.WifiOnly -> Res.string.autoplay_wifi_only
        AutoplayMode.Never -> Res.string.autoplay_never
    },
)

@Composable
fun UnmuteVideos.label(): String = stringResource(
    when (this) {
        UnmuteVideos.Never -> Res.string.unmute_videos_never
        UnmuteVideos.Remember -> Res.string.unmute_videos_remember
        UnmuteVideos.Always -> Res.string.unmute_videos_always
    },
)

@Composable
fun CommentSortMemory.label(): String = stringResource(
    when (this) {
        CommentSortMemory.Off -> Res.string.sort_memory_off
        CommentSortMemory.Subreddit -> Res.string.sort_memory_subreddit
        CommentSortMemory.Post -> Res.string.sort_memory_post
    },
)

@Composable
fun CollapseTapTarget.label(): String = stringResource(
    when (this) {
        CollapseTapTarget.Both -> Res.string.tap_collapse_both
        CollapseTapTarget.Header -> Res.string.tap_collapse_header
        CollapseTapTarget.Body -> Res.string.tap_collapse_body
        CollapseTapTarget.Off -> Res.string.tap_collapse_off
    },
)

@Composable
fun JumpMode.label(): String = stringResource(
    when (this) {
        JumpMode.Threads -> Res.string.jump_mode_threads
        JumpMode.NewComments -> Res.string.jump_mode_new_comments
    },
)

@Composable
fun JumpHorizontal.label(): String = stringResource(
    when (this) {
        JumpHorizontal.Left -> Res.string.jump_left
        JumpHorizontal.Center -> Res.string.jump_center
        JumpHorizontal.Right -> Res.string.jump_right
    },
)

@Composable
fun JumpVertical.label(): String = stringResource(
    when (this) {
        JumpVertical.Top -> Res.string.jump_top
        JumpVertical.Middle -> Res.string.jump_middle
        JumpVertical.Bottom -> Res.string.jump_bottom
    },
)

@Composable
fun CommentsTheme.label(): String = stringResource(
    when (this) {
        CommentsTheme.Spectrum -> Res.string.comments_theme_spectrum
        CommentsTheme.Ocean -> Res.string.comments_theme_ocean
    },
)

@Composable
fun SettingsCategory.title(): String = stringResource(
    when (this) {
        SettingsCategory.General -> Res.string.section_general
        SettingsCategory.Appearance -> Res.string.section_appearance
        SettingsCategory.Posts -> Res.string.section_posts
        SettingsCategory.Comments -> Res.string.section_comments
        SettingsCategory.Media -> Res.string.section_media
        SettingsCategory.Gestures -> Res.string.section_gestures
        SettingsCategory.Filters -> Res.string.section_filters
        SettingsCategory.AppLock -> Res.string.section_app_lock
    },
)

/** What's on the category's page, as its row in the list says it. */
@Composable
fun SettingsCategory.summary(): String = stringResource(
    when (this) {
        SettingsCategory.General -> Res.string.settings_general_summary
        SettingsCategory.Appearance -> Res.string.settings_appearance_summary
        SettingsCategory.Posts -> Res.string.settings_posts_summary
        SettingsCategory.Comments -> Res.string.settings_comments_summary
        SettingsCategory.Media -> Res.string.settings_media_summary
        SettingsCategory.Gestures -> Res.string.settings_gestures_summary
        SettingsCategory.Filters -> Res.string.settings_filters_summary
        SettingsCategory.AppLock -> Res.string.settings_app_lock_summary
    },
)

@Composable
fun LockDelay.label(): String = stringResource(
    when (this) {
        LockDelay.Immediately -> Res.string.lock_delay_immediately
        LockDelay.OneMinute -> Res.string.lock_delay_one_minute
        LockDelay.FiveMinutes -> Res.string.lock_delay_five_minutes
        LockDelay.FifteenMinutes -> Res.string.lock_delay_fifteen_minutes
        LockDelay.OneHour -> Res.string.lock_delay_one_hour
    },
)

@Composable
fun LinkOpener.label(): String = stringResource(
    when (this) {
        LinkOpener.InApp -> Res.string.link_opener_in_app
        LinkOpener.Browser -> Res.string.link_opener_browser
    },
)

@Composable
fun FoldAnimation.label(): String = stringResource(
    when (this) {
        FoldAnimation.SlideOpen -> Res.string.fold_animation_slide_open
        FoldAnimation.SettleIn -> Res.string.fold_animation_settle_in
        FoldAnimation.Book -> Res.string.fold_animation_book
        FoldAnimation.None -> Res.string.fold_animation_none
    },
)

/** The heading over a list's four swipe slots on the Gestures page. */
@Composable
fun SwipeList.title(): String = stringResource(
    when (this) {
        SwipeList.Posts -> Res.string.swipes_posts
        SwipeList.Comments -> Res.string.swipes_comments
        SwipeList.Inbox -> Res.string.swipes_inbox
        SwipeList.ProfilePosts -> Res.string.swipes_profile_posts
        SwipeList.ProfileComments -> Res.string.swipes_profile_comments
    },
)

@Composable
fun SwipeSlot.label(): String = stringResource(
    when (this) {
        SwipeSlot.LeadingShort -> Res.string.swipe_leading_short
        SwipeSlot.LeadingLong -> Res.string.swipe_leading_long
        SwipeSlot.TrailingShort -> Res.string.swipe_trailing_short
        SwipeSlot.TrailingLong -> Res.string.swipe_trailing_long
    },
)

/** A swipe command's name, as the action labels elsewhere in the app say it. */
@Composable
fun SwipeCommand.label(): String = stringResource(
    when (this) {
        SwipeCommand.None -> Res.string.swipe_none
        SwipeCommand.Upvote -> DsRes.string.action_upvote
        SwipeCommand.Downvote -> DsRes.string.action_downvote
        SwipeCommand.Save -> DsRes.string.action_save
        SwipeCommand.Reply -> DsRes.string.action_reply
        SwipeCommand.Hide -> DsRes.string.action_hide
        SwipeCommand.Collapse -> DsRes.string.action_collapse_thread
        SwipeCommand.MarkRead -> DsRes.string.action_mark_read
    },
)

/** A byte count the way Settings shows it: "312 MB", "1.5 GB". */
@Composable
internal fun byteSizeLabel(bytes: Long): String {
    val size = ByteSize.of(bytes)
    return stringResource(
        when (size.unit) {
            ByteSize.Unit.MB -> Res.string.byte_size_mb
            ByteSize.Unit.GB -> Res.string.byte_size_gb
        },
        size.amount,
    )
}
