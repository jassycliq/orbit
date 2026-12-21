package com.jassycliq.orbit.data.lemmy

import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.MessageThread
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.source.InboxRepository
import com.jassycliq.orbit.data.source.NotSignedInException
import com.jassycliq.orbit.data.source.SourceSessionScope
import com.jassycliq.orbit.data.source.UnsupportedBySourceException
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Lemmy's inbox: comment replies, mentions and private messages. Lemmy keeps them in three separate lists, so
 * All and Unread merge a page of each, newest first. Messages have no subject or threads on Lemmy: a
 * "thread" is every message with one person, and its id is that person's id.
 */
@Inject
@SingleIn(SourceSessionScope::class)
internal class LemmyInboxRepository(
    private val api: LemmyApiClient,
    private val session: LemmySession,
) : InboxRepository {

    private val _unread = MutableStateFlow(0)
    override val unreadCount: StateFlow<Int> = _unread.asStateFlow()

    override suspend fun refreshUnreadCount() {
        if (!api.isSignedIn()) {
            _unread.value = 0
            return
        }
        val counts = api.get("/user/unread_count")
        _unread.value = listOf("replies", "mentions", "private_messages").sumOf { counts.long(it)?.toInt() ?: 0 }
    }

    override suspend fun inbox(box: InboxBox, after: String?): Page<InboxItem> = coroutineScope {
        if (!api.isSignedIn()) throw NotSignedInException()
        val page = LemmyPaging.pageOf(after)
        val mapper = api.mapper()
        val me = session.personId()
        val unreadOnly = box == InboxBox.Unread
        val wantReplies = box in setOf(InboxBox.All, InboxBox.Unread, InboxBox.CommentReplies)
        val wantMentions = box in setOf(InboxBox.All, InboxBox.Unread, InboxBox.Mentions)
        val wantMessages = box in setOf(InboxBox.All, InboxBox.Unread, InboxBox.Messages, InboxBox.Sent)
        val query = mapOf("page" to page, "limit" to LemmyPaging.LIMIT, "sort" to "New", "unread_only" to unreadOnly.takeIf { it })
        val replies = async { if (wantReplies) api.get("/user/replies", query).arr("replies") else emptyList() }
        val mentions = async { if (wantMentions) api.get(api.dialect.mentionsPath, query).arr(api.dialect.mentionsKey) else emptyList() }
        val messages = async { if (wantMessages) api.get("/private_message/list", query - "sort").arr("private_messages") else emptyList() }
        val messageRows = messages.await().filter { view ->
            when (box) {
                InboxBox.Sent -> mapper.isSentBy(view, me)
                InboxBox.Messages, InboxBox.Unread, InboxBox.All -> !mapper.isSentBy(view, me)
                else -> true
            }
        }
        val items = replies.await().map { mapper.commentInboxItem(it, mention = false) } +
            mentions.await().map { mapper.commentInboxItem(it, mention = true) } +
            messageRows.map { mapper.messageInboxItem(it, me) }
        val fullest = maxOf(replies.await().size, mentions.await().size, messages.await().size)
        Page(items.sortedByDescending { it.createdUtcSeconds }, LemmyPaging.nextPage(page, fullest))
    }

    override suspend fun thread(threadId: String): MessageThread {
        if (!api.isSignedIn()) throw NotSignedInException()
        val partner = threadId.toLongOrNull() ?: throw IllegalArgumentException("Not a Lemmy conversation: $threadId")
        val mapper = api.mapper()
        val me = session.personId()
        val messages = ArrayList<JsonObject>()
        for (page in 1..THREAD_PAGES) {
            val batch = api.get("/private_message/list", mapOf("page" to page, "limit" to THREAD_PAGE_SIZE)).arr("private_messages")
            messages += batch.filter { view ->
                val creator = view.obj("creator")?.long("id")
                val recipient = view.obj("recipient")?.long("id")
                creator == partner || recipient == partner
            }
            if (batch.size < THREAD_PAGE_SIZE) break
        }
        val items = messages.map { mapper.messageInboxItem(it, me) }.sortedBy { it.createdUtcSeconds }
        return MessageThread(threadId, subject = "", messages = items)
    }

    override suspend fun setRead(items: Collection<ContentRef>, read: Boolean, unreadDelta: Int) {
        items.forEach { ref ->
            when (ref) {
                is ContentRef.Message ->
                    api.write("/private_message/mark_as_read", buildJsonObject { put("private_message_id", ref.lemmyId); put("read", read) })
                is ContentRef.Comment -> {
                    InboxIds.replyId(ref.id)?.let { reply ->
                        api.write("/comment/mark_as_read", buildJsonObject { put("comment_reply_id", reply); put("read", read) })
                    }
                    InboxIds.mentionId(ref.id)?.let { mention ->
                        if (api.dialect.mentionsAreReplies) {
                            api.write("/comment/mark_as_read", buildJsonObject { put("comment_reply_id", mention); put("read", read) })
                        } else {
                            api.write("/user/mention/mark_as_read", buildJsonObject { put("person_mention_id", mention); put("read", read) })
                        }
                    }
                }
                is ContentRef.Post -> Unit
            }
        }
        _unread.update { (it + unreadDelta).coerceAtLeast(0) }
    }

    override suspend fun markAllRead() {
        api.write("/user/mark_all_as_read", JsonObject(emptyMap()))
        _unread.value = 0
    }

    override suspend fun reply(parent: ContentRef, text: String): InboxItem? = when (parent) {
        is ContentRef.Message -> {
            val partner = InboxIds.partnerId(parent.id) ?: throw IllegalArgumentException("No recipient for ${parent.id}")
            val view = api.write("/private_message", buildJsonObject { put("content", text); put("recipient_id", partner) })
                .obj("private_message_view")
            view?.let { api.mapper().messageInboxItem(it, session.personId()) }
        }
        is ContentRef.Comment -> {
            val postId = api.get("/comment", mapOf("id" to parent.lemmyId)).obj("comment_view")?.obj("comment")?.long("post_id")
                ?: throw api.failure(404, "couldnt_find_comment")
            api.write("/comment", buildJsonObject { put(api.dialect.commentTextField, text); put("post_id", postId); put("parent_id", parent.lemmyId) })
            null
        }
        is ContentRef.Post -> throw UnsupportedBySourceException("Replying to posts from the inbox")
    }

    override suspend fun sendMessage(to: String, subject: String, text: String) {
        val recipient = api.get("/user", mapOf("username" to to, "limit" to 1)).obj("person_view")?.obj("person")?.long("id")
            ?: throw api.failure(404, "couldnt_find_person")
        // Lemmy and PieFed messages have no subject line, so it leads the message instead.
        val content = if (subject.isBlank()) text else "**${subject.trim()}**\n\n$text"
        api.write("/private_message", buildJsonObject { put("content", content); put("recipient_id", recipient) })
    }

    private companion object {
        const val THREAD_PAGES = 4
        const val THREAD_PAGE_SIZE = 50
    }
}
