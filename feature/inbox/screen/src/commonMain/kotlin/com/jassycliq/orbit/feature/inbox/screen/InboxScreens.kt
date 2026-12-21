package com.jassycliq.orbit.feature.inbox.screen

import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.slack.circuit.runtime.screen.Screen

/** The Inbox tab: Apollo's mailboxes (inbox, unread, messages, replies, mentions, sent). */
@CommonParcelize
data object InboxScreen : Screen, CommonParcelable

/** A private-message conversation as a chat, with a reply bar. [threadId] is the first message's id. */
@CommonParcelize
data class MessageThreadScreen(val threadId: String, val subject: String = "") : Screen, CommonParcelable
