package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.MessageThread
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.source.InboxRepository
import com.jassycliq.orbit.data.source.NotSignedInException
import com.jassycliq.orbit.data.source.SourceKey
import com.jassycliq.orbit.data.source.SourceSessionScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Inject
@SingleIn(SourceSessionScope::class)
@ContributesIntoMap(SourceSessionScope::class, binding = binding<InboxRepository>())
@SourceKey(SourceKind.Reddit)
internal class InboxRepositoryImpl(private val api: RedditApiClient) : InboxRepository {

    private val count = MutableStateFlow(0)
    override val unreadCount: StateFlow<Int> = count.asStateFlow()

    override suspend fun refreshUnreadCount() {
        count.value = if (api.isSignedIn()) InboxJson.inboxCount(api.get("/api/v1/me")) else 0
    }

    override suspend fun inbox(box: InboxBox, after: String?): Page<InboxItem> {
        requireSignedIn()
        val root = api.get("/message/${box.path}", mapOf("after" to after, "limit" to "50", "mark" to "false"))
        return InboxJson.listing(root)
    }

    override suspend fun thread(threadId: String): MessageThread {
        requireSignedIn()
        return InboxJson.thread(api.get("/message/messages/$threadId"), threadId)
    }

    override suspend fun setRead(items: Collection<ContentRef>, read: Boolean, unreadDelta: Int) {
        if (items.isEmpty()) return
        api.post(if (read) "/api/read_message" else "/api/unread_message", mapOf("id" to items.joinToString(",") { it.fullname }))
        count.update { (it + unreadDelta).coerceAtLeast(0) }
    }

    override suspend fun markAllRead() {
        api.post("/api/read_all_messages", emptyMap())
        count.value = 0
    }

    override suspend fun reply(parent: ContentRef, text: String): InboxItem? {
        val root = api.post("/api/comment", mapOf("api_type" to "json", "thing_id" to parent.fullname, "text" to text))
        return InboxJson.postedReply(root)
    }

    override suspend fun sendMessage(to: String, subject: String, text: String) {
        val root = api.post(
            "/api/compose",
            mapOf("api_type" to "json", "to" to to.removePrefix("u/").removePrefix("/u/"), "subject" to subject, "text" to text),
        )
        RedditJson.checkErrors(root)
    }

    private suspend fun requireSignedIn() {
        if (!api.isSignedIn()) throw NotSignedInException()
    }
}
