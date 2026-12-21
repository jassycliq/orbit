package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.core.model.CommentLink
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.InboxKinds
import com.jassycliq.orbit.core.model.MessageThread
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.VoteDirection
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/** Maps `/message/{box}` listings (t4 messages and t1 comment replies) to inbox models. */
internal object InboxJson {

    fun listing(root: JsonElement): Page<InboxItem> {
        val data = root.obj("data") ?: return Page(emptyList(), null)
        return Page(things(data.arr("children")), data.str("after"))
    }

    /** `/message/messages/{id}` returns the first message with the rest of the conversation in `replies`. */
    fun thread(root: JsonElement, threadId: String): MessageThread {
        val first = root.obj("data")?.arr("children").orEmpty().firstOrNull() as? JsonObject
            ?: error("Message not found")
        val firstData = first.obj("data") ?: error("Message not found")
        val replies = (firstData["replies"] as? JsonObject)?.obj("data")?.arr("children")
        val messages = (listOfNotNull(item(firstData, first.str("kind"))) + things(replies))
            .distinctBy { it.id }
            .sortedBy { it.createdUtcSeconds }
        return MessageThread(threadId, messages.firstOrNull()?.subject.orEmpty(), messages)
    }

    /** `/api/comment` with `api_type=json` echoes the new thing under `json.data.things`. */
    fun postedReply(root: JsonElement): InboxItem? {
        val json = root.obj("json") ?: return null
        val errors = json.arr("errors").orEmpty()
        if (errors.isNotEmpty()) {
            val text = (errors.first() as? JsonArray)?.getOrNull(1)?.let { (it as? JsonPrimitive)?.contentOrNull }
            throw RedditApiException(400, text ?: "Reddit rejected the reply.")
        }
        return things(json.obj("data")?.arr("things")).firstOrNull()
    }

    fun inboxCount(root: JsonElement): Int = (root as? JsonObject)?.int("inbox_count") ?: 0

    private fun things(children: JsonArray?): List<InboxItem> = children.orEmpty().mapNotNull { child ->
        val obj = child as? JsonObject ?: return@mapNotNull null
        obj.obj("data")?.let { item(it, obj.str("kind")) }
    }

    fun item(data: JsonObject, kind: String?): InboxItem? {
        if (kind != "t1" && kind != "t4") return null
        val id = data.str("id") ?: return null
        val subject = data.str("subject").orEmpty()
        val wasComment = data.bool("was_comment") ?: (kind == "t1")
        return InboxItem(
            id = id,
            kind = InboxKinds.of(wasComment, subject, data.str("type")),
            author = data.str("author") ?: "[deleted]",
            recipient = data.str("dest"),
            subject = subject,
            body = data.str("body").orEmpty(),
            subreddit = data.str("subreddit")?.takeIf { it.isNotBlank() },
            postTitle = data.str("link_title")?.takeIf { it.isNotBlank() },
            createdUtcSeconds = data.long("created_utc") ?: 0,
            isUnread = data.bool("new") ?: false,
            score = data.int("score") ?: 0,
            vote = when ((data["likes"] as? JsonPrimitive)?.booleanOrNull) {
                true -> VoteDirection.Up
                false -> VoteDirection.Down
                null -> VoteDirection.None
            },
            target = (data.str("context")?.takeIf { it.isNotBlank() } ?: data.str("permalink")?.takeIf { wasComment })
                ?.let(CommentLink::parse),
            threadId = if (wasComment) null else data.str("first_message_name")?.removePrefix("t4_") ?: id,
        )
    }

    private fun JsonElement.obj(key: String): JsonObject? = (this as? JsonObject)?.get(key) as? JsonObject
    private fun JsonObject.arr(key: String): JsonArray? = this[key] as? JsonArray
    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull
    private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.let { it.intOrNull ?: it.doubleOrNull?.toInt() }
    private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.let { it.longOrNull ?: it.doubleOrNull?.toLong() }
    private fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull
}
