package com.jassycliq.orbit.feature.inbox

import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.model.InboxBox
import com.jassycliq.orbit.feature.inbox.resources.Res
import com.jassycliq.orbit.feature.inbox.resources.inbox_box_all
import com.jassycliq.orbit.feature.inbox.resources.inbox_box_comment_replies
import com.jassycliq.orbit.feature.inbox.resources.inbox_box_mentions
import com.jassycliq.orbit.feature.inbox.resources.inbox_box_messages
import com.jassycliq.orbit.feature.inbox.resources.inbox_box_post_replies
import com.jassycliq.orbit.feature.inbox.resources.inbox_box_sent
import com.jassycliq.orbit.feature.inbox.resources.inbox_box_unread
import org.jetbrains.compose.resources.stringResource

/** Apollo's name for each mailbox. */
@Composable
fun InboxBox.label(): String = stringResource(
    when (this) {
        InboxBox.All -> Res.string.inbox_box_all
        InboxBox.Unread -> Res.string.inbox_box_unread
        InboxBox.Messages -> Res.string.inbox_box_messages
        InboxBox.CommentReplies -> Res.string.inbox_box_comment_replies
        InboxBox.PostReplies -> Res.string.inbox_box_post_replies
        InboxBox.Mentions -> Res.string.inbox_box_mentions
        InboxBox.Sent -> Res.string.inbox_box_sent
    },
)
