package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.core.model.TimeRange

/** Reddit's own names for Orbit's source-neutral types: fullnames, sort and listing paths. */
internal val ContentRef.fullname: String
    get() = when (this) {
        is ContentRef.Post -> "t3_$id"
        is ContentRef.Comment -> "t1_$id"
        is ContentRef.Message -> "t4_$id"
    }

internal val FeedSort.path: String get() = name.lowercase()

/** `/search`'s `sort`. */
internal val SearchSort.apiValue: String get() = name.lowercase()

internal val TimeRange.apiValue: String get() = name.lowercase()

internal val CommentSort.apiValue: String get() = if (this == CommentSort.Live) "new" else name.lowercase()

internal val ProfileSort.apiValue: String get() = name.lowercase()

/** The `/user/{name}/{path}` listing. */
internal val ProfileSection.path: String
    get() = when (this) {
        ProfileSection.Overview -> "overview"
        ProfileSection.Posts -> "submitted"
        ProfileSection.Comments -> "comments"
        ProfileSection.Saved -> "saved"
        ProfileSection.Upvoted -> "upvoted"
        ProfileSection.Hidden -> "hidden"
        ProfileSection.Friends -> "friends"
        ProfileSection.RecentlyRead -> "recently_read"
    }

/** The `/message/{path}` listing. */
internal val InboxBox.path: String
    get() = when (this) {
        InboxBox.All -> "inbox"
        InboxBox.Unread -> "unread"
        InboxBox.Messages -> "messages"
        InboxBox.CommentReplies -> "comments"
        InboxBox.PostReplies -> "selfreply"
        InboxBox.Mentions -> "mentions"
        InboxBox.Sent -> "sent"
    }
