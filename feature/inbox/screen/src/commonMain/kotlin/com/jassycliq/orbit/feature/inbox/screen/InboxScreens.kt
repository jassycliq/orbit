package com.jassycliq.orbit.feature.inbox.screen

import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.jassycliq.orbit.core.navigation.PaneContent
import com.jassycliq.orbit.core.navigation.PaneDetailScreen
import com.jassycliq.orbit.core.navigation.PaneListScreen
import com.slack.circuit.runtime.screen.Screen

/** The Inbox tab: Apollo's mailboxes (inbox, unread, messages, replies, mentions, sent). */
@CommonParcelize
data object InboxScreen : PaneListScreen, CommonParcelable {
    // Replies to your posts and comments open the post beside the list, messages their conversation.
    override val opensBeside: Set<PaneContent> get() = setOf(PaneContent.Post, PaneContent.Message)
}

/** A private-message conversation as a chat, with a reply bar. [threadId] is the first message's id. */
@CommonParcelize
data class MessageThreadScreen(val threadId: String, val subject: String = "") : PaneDetailScreen, CommonParcelable {
    override val paneContent: PaneContent get() = PaneContent.Message
}
