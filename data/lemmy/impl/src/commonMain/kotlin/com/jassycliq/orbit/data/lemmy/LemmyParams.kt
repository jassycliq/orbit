package com.jassycliq.orbit.data.lemmy

import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.core.model.SignInMethod
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.SourceFeature
import com.jassycliq.orbit.core.model.TimeRange
import kotlinx.serialization.json.JsonObject

/**
 * What Orbit can do on Lemmy (API v3): no friends, user follows, post or user flair, crossposts or karma. ShareLinks here
 * means looking up other instances' links on this one (`resolve_object`).
 */
internal val LemmyCapabilities = SourceCapabilities(
    features = SourceFeature.entries.toSet() - setOf(
        SourceFeature.Friends,
        SourceFeature.FollowUsers,
        SourceFeature.PostFlair,
        SourceFeature.UserFlair,
        SourceFeature.Crosspost,
        SourceFeature.Karma,
        // Lemmy keeps rules in the community description (the sidebar) and has no multireddits.
        SourceFeature.CommunityRules,
        SourceFeature.Multireddits,
        // Lemmy marks NSFW on a post, but has no spoiler flag.
        SourceFeature.MarkSpoiler,
    ),
    feedSorts = FeedSort.entries,
    commentSorts = listOf(CommentSort.Confidence, CommentSort.Top, CommentSort.New, CommentSort.Controversial, CommentSort.Old, CommentSort.Live),
    profileSorts = ProfileSort.entries,
    timeRanges = TimeRange.entries,
    profileSections = listOf(
        ProfileSection.Overview,
        ProfileSection.Posts,
        ProfileSection.Comments,
        ProfileSection.Saved,
        ProfileSection.Upvoted,
        ProfileSection.RecentlyRead,
    ),
    inboxBoxes = listOf(InboxBox.All, InboxBox.Unread, InboxBox.Messages, InboxBox.CommentReplies, InboxBox.Mentions, InboxBox.Sent),
    // Lemmy's search has no relevance ranking, so it opens on Top (all time).
    searchSorts = listOf(SearchSort.Top, SearchSort.Hot, SearchSort.New, SearchSort.Comments),
    signIn = SignInMethod.Password,
)

/**
 * [base] for an instance, given its `/site` answer (null when it couldn't be read). Lemmy keeps the downvote
 * switch in `site_view.local_site`, PieFed in `site`.
 */
internal fun lemmyCapabilities(base: SourceCapabilities, site: JsonObject?): SourceCapabilities {
    val downvotes = site?.obj("site_view")?.obj("local_site")?.bool("enable_downvotes") ?: site?.obj("site")?.bool("enable_downvotes")
    return if (downvotes == false) base.without(listOf(SourceFeature.Downvote)) else base
}

/** Lemmy's `SortType` for a feed or profile sort; Top folds the time range into the name (`TopWeek`). */
internal fun sortType(sort: FeedSort, time: TimeRange?): String = when (sort) {
    FeedSort.Best -> "Scaled"
    FeedSort.Hot -> "Hot"
    FeedSort.New -> "New"
    FeedSort.Rising -> "Active"
    FeedSort.Controversial -> "Controversial"
    FeedSort.Top -> topSort(time)
}

internal fun sortType(sort: ProfileSort, time: TimeRange?): String = when (sort) {
    ProfileSort.New -> "New"
    ProfileSort.Hot -> "Hot"
    ProfileSort.Top -> topSort(time)
    ProfileSort.Controversial -> "Controversial"
}

/** `/search`'s `sort`: Top defaults to all time there, since a search isn't about what's new today. */
internal fun sortType(sort: SearchSort, time: TimeRange?): String = when (sort) {
    SearchSort.Relevance -> "Relevance"
    SearchSort.Hot -> "Hot"
    SearchSort.New -> "New"
    SearchSort.Comments -> "MostComments"
    SearchSort.Top -> topSort(time ?: TimeRange.All)
}

private fun topSort(time: TimeRange?): String = when (time ?: TimeRange.Day) {
    TimeRange.Hour -> "TopHour"
    TimeRange.Day -> "TopDay"
    TimeRange.Week -> "TopWeek"
    TimeRange.Month -> "TopMonth"
    TimeRange.Year -> "TopYear"
    TimeRange.All -> "TopAll"
}

/** Lemmy's `CommentSortType`. Q&A isn't offered, so it reads as Hot. */
internal val CommentSort.lemmyValue: String
    get() = when (this) {
        CommentSort.Confidence, CommentSort.QA -> "Hot"
        CommentSort.Top -> "Top"
        CommentSort.New, CommentSort.Live -> "New"
        CommentSort.Controversial -> "Controversial"
        CommentSort.Old -> "Old"
    }

/**
 * Lemmy ids are numbers. Inbox rows carry extra ids after a `~` (the reply, mention or conversation partner
 * Lemmy needs to mark them read or answer them), so the item's own id is what comes before it.
 */
internal val ContentRef.lemmyId: Long
    get() = id.substringBefore(InboxIds.SEPARATOR).toLongOrNull() ?: throw IllegalArgumentException("Not a Lemmy id: $id")

/** How inbox rows pack the second id Lemmy needs into [ContentRef.id]: `<comment>~r<reply>` and so on. */
internal object InboxIds {
    const val SEPARATOR = '~'
    private const val REPLY = 'r'
    private const val MENTION = 'm'
    private const val PARTNER = 'p'

    fun reply(commentId: Long, replyId: Long) = "$commentId$SEPARATOR$REPLY$replyId"
    fun mention(commentId: Long, mentionId: Long) = "$commentId$SEPARATOR$MENTION$mentionId"
    fun message(messageId: Long, partnerId: Long) = "$messageId$SEPARATOR$PARTNER$partnerId"

    fun replyId(id: String): Long? = extra(id, REPLY)
    fun mentionId(id: String): Long? = extra(id, MENTION)
    fun partnerId(id: String): Long? = extra(id, PARTNER)

    private fun extra(id: String, kind: Char): Long? =
        id.substringAfter(SEPARATOR, "").takeIf { it.firstOrNull() == kind }?.drop(1)?.toLongOrNull()
}

/**
 * Page cursors for Lemmy listings. Post lists hand back an opaque `next_page` cursor; everything else pages by
 * number, which Orbit passes around as the next page's number.
 */
internal object LemmyPaging {
    const val LIMIT = 25

    fun pageOf(after: String?): Int = after?.toIntOrNull()?.coerceAtLeast(1) ?: 1

    fun nextPage(page: Int, returned: Int, limit: Int = LIMIT): String? = if (returned >= limit) (page + 1).toString() else null
}
