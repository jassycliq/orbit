package com.jassycliq.orbit.data.source.cache

import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentTree
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.MessageThread
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.PostWithComments
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.model.withRead
import com.jassycliq.orbit.data.source.CacheKey

/**
 * Something the user did, as a change to cached answers. It can meet the same answer twice (once when it's made, once
 * more on a load that started before it), so applying it again changes nothing. A null post or item drops the row.
 */
internal class ContentEdit(
    private val post: (Post) -> Post? = { it },
    private val comments: (List<CommentNode>) -> List<CommentNode> = { it },
    private val item: (ProfileItem) -> ProfileItem? = { item -> if (item is ProfileItem.PostItem) post(item.post)?.let { item.copy(post = it) } else item },
    private val messages: (List<InboxItem>) -> List<InboxItem> = { it },
    /** Only this thread, for something that isn't about one post or comment. */
    private val only: CacheKey.Thread? = null,
    /** Kept on every later load of [only] too: replies the user expanded, which a fresh thread folds up again. */
    val lasting: Boolean = false,
) {
    @Suppress("UNCHECKED_CAST")
    fun <T : Any> applyTo(key: CacheKey<T>, value: T): T = when (key) {
        is CacheKey.Thread -> if (only == null || only == key) thread(value as PostWithComments) else value
        is CacheKey.Feed -> (value as Page<Post>).let { page -> page.copy(items = page.items.mapNotNull(::applyTo)) }
        is CacheKey.ProfileList -> (value as Page<ProfileItem>).let { page -> page.copy(items = page.items.mapNotNull(item)) }
        is CacheKey.Inbox -> (value as Page<InboxItem>).let { it.copy(items = messages(it.items)) }
        is CacheKey.Conversation -> (value as MessageThread).let { it.copy(messages = messages(it.messages)) }
        is CacheKey.Profile -> value
    } as T

    fun applyTo(value: Post): Post? = post(value)

    // A post the user hid still has its page.
    private fun thread(value: PostWithComments) = value.copy(post = post(value.post) ?: value.post, comments = comments(value.comments))

    companion object {
        fun vote(target: ContentRef, direction: VoteDirection): ContentEdit {
            fun Post.voted() = if (ref == target && vote != direction) copy(vote = direction, score = score + vote.scoreDeltaTo(direction)) else this
            return ContentEdit(
                post = { it.voted() },
                comments = onComment(target) {
                    if (it.vote == direction) it else it.copy(vote = direction, score = it.score + it.vote.scoreDeltaTo(direction))
                },
                item = { if (it.ref == target && it.vote != direction) it.withVote(direction) else it },
            )
        }

        fun saved(target: ContentRef, saved: Boolean) = ContentEdit(
            post = { if (it.ref == target) it.copy(isSaved = saved) else it },
            comments = onComment(target) { it.copy(isSaved = saved) },
            item = { if (it.ref == target) it.withSaved(saved) else it },
        )

        fun deleted(target: ContentRef) = ContentEdit(
            post = { it.takeIf { it.ref != target } },
            comments = { tree -> if (target is ContentRef.Comment) CommentTree.delete(tree, target.id) else tree },
            item = { it.takeIf { it.ref != target } },
        )

        fun hidden(targets: Set<ContentRef>) = ContentEdit(
            post = { it.takeIf { it.ref !in targets } },
            // Profiles list hidden posts on purpose.
            item = { it },
        )

        fun text(target: ContentRef, text: String, atSeconds: Long) = ContentEdit(
            post = { if (it.ref == target) it.copy(selfText = text, editedUtcSeconds = atSeconds) else it },
            comments = onComment(target) { it.copy(body = text, editedUtcSeconds = atSeconds) },
        )

        fun post(target: ContentRef.Post, change: (Post) -> Post) = ContentEdit(post = { if (it.ref == target) change(it) else it })

        fun replied(parent: ContentRef, reply: CommentNode.Comment) = ContentEdit(
            comments = { tree ->
                val known = CommentTree.find(tree, reply.id) != null
                // A reply to the post itself doesn't say which thread is that post's, so its next load brings it.
                if (known || parent !is ContentRef.Comment) tree else CommentTree.insertReply(tree, parent.id, reply)
            },
        )

        fun expanded(thread: CacheKey.Thread, more: CommentNode.More, loaded: List<CommentNode>) = ContentEdit(
            comments = { CommentTree.replaceMore(it, more.id, loaded) },
            only = thread,
            lasting = true,
        )

        fun read(items: Set<ContentRef>, read: Boolean) = ContentEdit(messages = { it.withRead(items, read).first })

        fun allRead() = ContentEdit(messages = { list -> list.map { it.copy(isUnread = false) } })

        private fun onComment(target: ContentRef, change: (CommentNode.Comment) -> CommentNode.Comment): (List<CommentNode>) -> List<CommentNode> =
            { tree -> if (target is ContentRef.Comment) CommentTree.update(tree, target.id, change) else tree }
    }
}
