package com.jassycliq.orbit.data.source.active

import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.MessageThread
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.source.InboxRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.StateFlow

/** The [InboxRepository] features get: the picked source's inbox and unread badge. */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
internal class ActiveInboxRepository(
    private val sources: Map<SourceKind, InboxRepository>,
    private val active: ActiveSource,
) : InboxRepository {

    private suspend fun source(): InboxRepository = sources.pick(active.current())

    override val unreadCount: StateFlow<Int> = active.follow(sources, 0) { it.unreadCount }

    override suspend fun refreshUnreadCount() = source().refreshUnreadCount()

    override suspend fun inbox(box: InboxBox, after: String?): Page<InboxItem> = source().inbox(box, after)

    override suspend fun thread(threadId: String): MessageThread = source().thread(threadId)

    override suspend fun setRead(items: Collection<ContentRef>, read: Boolean, unreadDelta: Int) =
        source().setRead(items, read, unreadDelta)

    override suspend fun markAllRead() = source().markAllRead()

    override suspend fun reply(parent: ContentRef, text: String): InboxItem? = source().reply(parent, text)

    override suspend fun sendMessage(to: String, subject: String, text: String) = source().sendMessage(to, subject, text)
}
