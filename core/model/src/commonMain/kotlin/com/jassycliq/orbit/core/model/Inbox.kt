package com.jassycliq.orbit.core.model

import kotlinx.serialization.Serializable

/** Apollo's "Boxes": the mailboxes the inbox can show. A source lists its own in [SourceCapabilities.inboxBoxes]. */
enum class InboxBox {
    All,
    Unread,
    Messages,
    CommentReplies,
    PostReplies,
    Mentions,
    Sent,
}

/** One row of an inbox listing: a private message, or a comment that replied to / mentioned you. */
@Serializable
data class InboxItem(
    /** The item's id on its source, without any kind prefix. */
    val id: String,
    val kind: Kind,
    val author: String,
    /** The other party's name for sent messages, null otherwise. */
    val recipient: String?,
    val subject: String,
    val body: String,
    val subreddit: String?,
    /** Title of the post a comment reply belongs to. */
    val postTitle: String?,
    val createdUtcSeconds: Long,
    val isUnread: Boolean,
    val score: Int,
    val vote: VoteDirection,
    /** The post and comment a comment reply or mention points at, for opening its thread; null for messages. */
    val target: CommentLink?,
    /** For messages: the id of the conversation's first message (the thread to open). */
    val threadId: String?,
) {
    enum class Kind { Message, CommentReply, PostReply, Mention }

    val isComment: Boolean get() = kind != Kind.Message
    val ref: ContentRef get() = if (isComment) ContentRef.Comment(id) else ContentRef.Message(id)
}

/** Where a comment lives: its community, post and (optionally) the comment itself. */
@Serializable
data class CommentLink(val subreddit: String, val postId: String, val commentId: String?) {
    companion object {
        /** Splits a Reddit-style `/r/{sub}/comments/{postId}/{slug}/{commentId}/` permalink. */
        fun parse(permalink: String): CommentLink? {
            val parts = permalink.substringBefore('?').split('/').filter { it.isNotEmpty() }
            val c = parts.indexOf("comments")
            if (c < 0 || c + 1 >= parts.size) return null
            val sub = if (c >= 2 && parts[c - 2] == "r") parts[c - 1] else ""
            return CommentLink(sub, parts[c + 1], parts.getOrNull(c + 3))
        }
    }
}

/** A private-message conversation, oldest message first. */
@Serializable
data class MessageThread(val id: String, val subject: String, val messages: List<InboxItem>) {
    /** The other person in the conversation, from [me]'s point of view. */
    fun partner(me: String?): String? = messages.firstNotNullOfOrNull { msg ->
        when {
            !msg.author.equals(me, ignoreCase = true) -> msg.author
            else -> msg.recipient?.takeUnless { it.equals(me, ignoreCase = true) }
        }
    }

    val unreadIds: List<ContentRef> get() = messages.filter { it.isUnread }.map { it.ref }
}

object InboxKinds {
    /** Reddit marks comment rows with `was_comment` and tells them apart only by subject. */
    fun of(wasComment: Boolean, subject: String, type: String?): InboxItem.Kind = when {
        !wasComment -> InboxItem.Kind.Message
        type == "username_mention" || subject.equals("username mention", ignoreCase = true) -> InboxItem.Kind.Mention
        type == "post_reply" || subject.equals("post reply", ignoreCase = true) -> InboxItem.Kind.PostReply
        else -> InboxItem.Kind.CommentReply
    }
}

/** Applies a read/unread change to a list, returning the new list and how much the unread count moved. */
fun List<InboxItem>.withRead(refs: Set<ContentRef>, read: Boolean): Pair<List<InboxItem>, Int> {
    var delta = 0
    val updated = map { item ->
        if (item.ref in refs && item.isUnread == read) {
            delta += if (read) -1 else 1
            item.copy(isUnread = !read)
        } else {
            item
        }
    }
    return updated to delta
}
