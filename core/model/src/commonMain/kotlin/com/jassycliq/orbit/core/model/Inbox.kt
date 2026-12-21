package com.jassycliq.orbit.core.model

/** Apollo's "Boxes": the mailboxes the inbox can show. [path] is the `/message/{path}` listing. */
enum class InboxBox(val label: String, val path: String) {
    All("Inbox", "inbox"),
    Unread("Unread", "unread"),
    Messages("Messages", "messages"),
    CommentReplies("Comment Replies", "comments"),
    PostReplies("Post Replies", "selfreply"),
    Mentions("Username Mentions", "mentions"),
    Sent("Sent", "sent"),
}

/** One row of an inbox listing: a private message, or a comment that replied to / mentioned you. */
data class InboxItem(
    /** Base-36 id without the kind prefix. */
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
    /** Permalink with `?context=3` for comment replies; null for messages. */
    val context: String?,
    /** For messages: the id of the conversation's first message (the thread to open). */
    val threadId: String?,
) {
    enum class Kind { Message, CommentReply, PostReply, Mention }

    val isComment: Boolean get() = kind != Kind.Message
    val fullname: String get() = (if (isComment) "t1_" else "t4_") + id

    /** Post and comment ids parsed from [context], for opening the thread. */
    val target: CommentLink? get() = context?.let(CommentLink::parse)
}

/** A `/r/{sub}/comments/{postId}/{slug}/{commentId}/` permalink, split into its parts. */
data class CommentLink(val subreddit: String, val postId: String, val commentId: String?) {
    companion object {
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
data class MessageThread(val id: String, val subject: String, val messages: List<InboxItem>) {
    /** The other person in the conversation, from [me]'s point of view. */
    fun partner(me: String?): String? = messages.firstNotNullOfOrNull { msg ->
        when {
            !msg.author.equals(me, ignoreCase = true) -> msg.author
            else -> msg.recipient?.takeUnless { it.equals(me, ignoreCase = true) }
        }
    }

    val unreadIds: List<String> get() = messages.filter { it.isUnread }.map { it.fullname }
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
fun List<InboxItem>.withRead(fullnames: Set<String>, read: Boolean): Pair<List<InboxItem>, Int> {
    var delta = 0
    val updated = map { item ->
        if (item.fullname in fullnames && item.isUnread == read) {
            delta += if (read) -1 else 1
            item.copy(isUnread = !read)
        } else {
            item
        }
    }
    return updated to delta
}
