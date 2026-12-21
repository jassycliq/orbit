package com.jassycliq.orbit.data.source

import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.MessageThread
import com.jassycliq.orbit.core.model.Page
import kotlinx.coroutines.flow.StateFlow

/**
 * The signed-in user's inbox: mailboxes, private-message threads, read state and the unread count shown
 * as a badge on the Inbox tab. Everything here needs a signed-in user ([NotSignedInException] otherwise),
 * except [unreadCount], which is 0 while signed out.
 */
interface InboxRepository {
    val unreadCount: StateFlow<Int>

    /** Re-reads the unread count from the source (resets it to 0 when signed out). */
    suspend fun refreshUnreadCount()

    /** One page of a mailbox. Listing doesn't change read state; use [setRead]. */
    suspend fun inbox(box: InboxBox, after: String?): Page<InboxItem>

    /** A private-message conversation, oldest first. [threadId] is [com.jassycliq.orbit.core.model.InboxItem.threadId]. */
    suspend fun thread(threadId: String): MessageThread

    /**
     * Marks messages or comment replies read or unread. [unreadDelta] is how much that moves the unread
     * count, applied to [unreadCount] right away.
     */
    suspend fun setRead(items: Collection<ContentRef>, read: Boolean, unreadDelta: Int)

    suspend fun markAllRead()

    /** Replies to a message or comment; returns the posted reply when the source echoes it back. */
    suspend fun reply(parent: ContentRef, text: String): InboxItem?

    /** Sends a new private message to user [to]. */
    suspend fun sendMessage(to: String, subject: String, text: String)
}
