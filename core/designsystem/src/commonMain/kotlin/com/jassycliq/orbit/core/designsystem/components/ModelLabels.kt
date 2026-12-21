package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.comment_sort_best
import com.jassycliq.orbit.core.designsystem.resources.comment_sort_old
import com.jassycliq.orbit.core.designsystem.resources.comment_sort_qa
import com.jassycliq.orbit.core.designsystem.resources.comment_sort_live
import com.jassycliq.orbit.core.designsystem.resources.profile_section_comments
import com.jassycliq.orbit.core.designsystem.resources.profile_section_friends
import com.jassycliq.orbit.core.designsystem.resources.profile_section_hidden
import com.jassycliq.orbit.core.designsystem.resources.profile_section_overview
import com.jassycliq.orbit.core.designsystem.resources.profile_section_posts
import com.jassycliq.orbit.core.designsystem.resources.profile_section_recently_read
import com.jassycliq.orbit.core.designsystem.resources.profile_section_saved
import com.jassycliq.orbit.core.designsystem.resources.profile_section_upvoted
import com.jassycliq.orbit.core.designsystem.resources.sort_best
import com.jassycliq.orbit.core.designsystem.resources.sort_controversial
import com.jassycliq.orbit.core.designsystem.resources.sort_hot
import com.jassycliq.orbit.core.designsystem.resources.sort_new
import com.jassycliq.orbit.core.designsystem.resources.sort_most_comments
import com.jassycliq.orbit.core.designsystem.resources.sort_relevance
import com.jassycliq.orbit.core.designsystem.resources.sort_rising
import com.jassycliq.orbit.core.designsystem.resources.sort_top
import com.jassycliq.orbit.core.designsystem.resources.source_lemmy
import com.jassycliq.orbit.core.designsystem.resources.source_piefed
import com.jassycliq.orbit.core.designsystem.resources.source_reddit
import com.jassycliq.orbit.core.designsystem.resources.time_range_all
import com.jassycliq.orbit.core.designsystem.resources.time_range_day
import com.jassycliq.orbit.core.designsystem.resources.time_range_hour
import com.jassycliq.orbit.core.designsystem.resources.time_range_month
import com.jassycliq.orbit.core.designsystem.resources.time_range_week
import com.jassycliq.orbit.core.designsystem.resources.time_range_year
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.model.TimeRange
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Display names for :core:model enums that more than one feature shows. :core:model stays free of
// Compose, so the text lives here as resources; feature-only enums map their labels in their own module.

val FeedSort.labelRes: StringResource
    get() = when (this) {
        FeedSort.Best -> Res.string.sort_best
        FeedSort.Hot -> Res.string.sort_hot
        FeedSort.New -> Res.string.sort_new
        FeedSort.Top -> Res.string.sort_top
        FeedSort.Rising -> Res.string.sort_rising
        FeedSort.Controversial -> Res.string.sort_controversial
    }

val SearchSort.labelRes: StringResource
    get() = when (this) {
        SearchSort.Relevance -> Res.string.sort_relevance
        SearchSort.Hot -> Res.string.sort_hot
        SearchSort.Top -> Res.string.sort_top
        SearchSort.New -> Res.string.sort_new
        SearchSort.Comments -> Res.string.sort_most_comments
    }

val ProfileSort.labelRes: StringResource
    get() = when (this) {
        ProfileSort.New -> Res.string.sort_new
        ProfileSort.Hot -> Res.string.sort_hot
        ProfileSort.Top -> Res.string.sort_top
        ProfileSort.Controversial -> Res.string.sort_controversial
    }

val CommentSort.labelRes: StringResource
    get() = when (this) {
        CommentSort.Confidence -> Res.string.comment_sort_best
        CommentSort.Top -> Res.string.sort_top
        CommentSort.New -> Res.string.sort_new
        CommentSort.Controversial -> Res.string.sort_controversial
        CommentSort.Old -> Res.string.comment_sort_old
        CommentSort.QA -> Res.string.comment_sort_qa
        CommentSort.Live -> Res.string.comment_sort_live
    }

val TimeRange.labelRes: StringResource
    get() = when (this) {
        TimeRange.Hour -> Res.string.time_range_hour
        TimeRange.Day -> Res.string.time_range_day
        TimeRange.Week -> Res.string.time_range_week
        TimeRange.Month -> Res.string.time_range_month
        TimeRange.Year -> Res.string.time_range_year
        TimeRange.All -> Res.string.time_range_all
    }

val ProfileSection.labelRes: StringResource
    get() = when (this) {
        ProfileSection.Overview -> Res.string.profile_section_overview
        ProfileSection.Posts -> Res.string.profile_section_posts
        ProfileSection.Comments -> Res.string.profile_section_comments
        ProfileSection.Saved -> Res.string.profile_section_saved
        ProfileSection.Upvoted -> Res.string.profile_section_upvoted
        ProfileSection.Hidden -> Res.string.profile_section_hidden
        ProfileSection.Friends -> Res.string.profile_section_friends
        ProfileSection.RecentlyRead -> Res.string.profile_section_recently_read
    }

val SourceKind.labelRes: StringResource
    get() = when (this) {
        SourceKind.Reddit -> Res.string.source_reddit
        SourceKind.Lemmy -> Res.string.source_lemmy
        SourceKind.PieFed -> Res.string.source_piefed
    }

@Composable fun SourceKind.label(): String = stringResource(labelRes)

@Composable fun FeedSort.label(): String = stringResource(labelRes)

@Composable fun SearchSort.label(): String = stringResource(labelRes)

@Composable fun ProfileSort.label(): String = stringResource(labelRes)

@Composable fun CommentSort.label(): String = stringResource(labelRes)

@Composable fun TimeRange.label(): String = stringResource(labelRes)

@Composable fun ProfileSection.label(): String = stringResource(labelRes)
