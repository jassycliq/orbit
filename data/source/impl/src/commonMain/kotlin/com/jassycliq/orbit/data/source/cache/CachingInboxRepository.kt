package com.jassycliq.orbit.data.source.cache

import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.MessageThread
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.data.source.CacheKey
import com.jassycliq.orbit.data.source.InboxRepository

/** The account's inbox with what it loads and marks read kept in [cache], like [CachingContentRepository]. */
internal class CachingInboxRepository(
    private val source: InboxRepository,
    private val cache: AccountContentCache,
) : InboxRepository by source {
    override suspend fun inbox(box: InboxBox, after: String?): Page<InboxItem> =
        if (after == null) cache.load(CacheKey.Inbox(box)) { source.inbox(box, after = null) } else source.inbox(box, after)

    override suspend fun thread(threadId: String): MessageThread = cache.load(CacheKey.Conversation(threadId)) { source.thread(threadId) }

    override suspend fun setRead(items: Collection<ContentRef>, read: Boolean, unreadDelta: Int) =
        cache.optimistic(ContentEdit.read(items.toSet(), read)) { source.setRead(items, read, unreadDelta) }

    override suspend fun markAllRead() = cache.optimistic(ContentEdit.allRead()) { source.markAllRead() }
}
