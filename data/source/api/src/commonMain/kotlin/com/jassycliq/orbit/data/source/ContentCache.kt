package com.jassycliq.orbit.data.source

import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.MessageThread
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.PostWithComments
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UserProfile

/**
 * What the active account loaded before, for a screen to show at once while it asks [ContentRepository] or
 * [InboxRepository] again. Those always go to the source; everything they load lands here, along with the votes,
 * saves and edits made through them. Each account has its own, on this device, and it's gone once the account is
 * signed out.
 */
interface ContentCache {
    /** What's in memory for [key], ready for a screen's first frame. */
    fun <T : Any> peek(key: CacheKey<T>): T?

    /** The same, reading what an earlier run of the app left on disk when memory has nothing. */
    suspend fun <T : Any> get(key: CacheKey<T>): T?

    /** A post seen in any listing or thread, so its page can open on it before the comments load. */
    fun post(id: String): Post?

    /** The thread last loaded for [postId] in memory, in [sort] or, when null, whichever sort that was. */
    fun latestThread(postId: String, sort: CommentSort?, commentId: String?, context: Int): CachedThread?
}

data class CachedThread(val sort: CommentSort, val thread: PostWithComments)

/** What a cached answer belongs to: the request, minus anything that says which account or source it went to. */
sealed interface CacheKey<T : Any> {
    /** The same in every version of the app, since it names the file on disk. */
    val id: String

    data class Thread(val postId: String, val sort: CommentSort, val commentId: String? = null, val context: Int = 0) : CacheKey<PostWithComments> {
        override val id: String get() = "thread/$postId/${sort.name}/${commentId.orEmpty()}/$context"
    }

    /** A feed's first page. */
    data class Feed(val community: String?, val sort: FeedSort, val time: TimeRange?) : CacheKey<Page<Post>> {
        override val id: String get() = "feed/${community.orEmpty().lowercase()}/${sort.name}/${time?.name.orEmpty()}"
    }

    data class Profile(val username: String) : CacheKey<UserProfile> {
        override val id: String get() = "profile/${username.lowercase()}"
    }

    /** The first page of a profile's list. */
    data class ProfileList(val username: String, val section: ProfileSection, val sort: ProfileSort, val time: TimeRange?) : CacheKey<Page<ProfileItem>> {
        override val id: String get() = "list/${username.lowercase()}/${section.name}/${sort.name}/${time?.name.orEmpty()}"
    }

    /** A mailbox's first page. */
    data class Inbox(val box: InboxBox) : CacheKey<Page<InboxItem>> {
        override val id: String get() = "inbox/${box.name}"
    }

    data class Conversation(val threadId: String) : CacheKey<MessageThread> {
        override val id: String get() = "conversation/$threadId"
    }
}
