package com.jassycliq.orbit.feature.post

import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.VoteDirection
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface PostEvent : CircuitUiEvent {
    data object Refresh : PostEvent
    data class ChangeSort(val sort: CommentSort) : PostEvent

    /** Tap a comment: collapse/expand its subtree. */
    data class ToggleCollapse(val commentId: String) : PostEvent

    /** Collapse the whole top-level thread this comment belongs to. */
    data class CollapseToTop(val topLevelId: String) : PostEvent
    data class LoadMore(val more: CommentNode.More) : PostEvent
    data class VotePost(val direction: VoteDirection) : PostEvent
    data object ToggleSavePost : PostEvent
    data class VoteComment(val comment: CommentNode.Comment, val direction: VoteDirection) : PostEvent
    data class ToggleSaveComment(val comment: CommentNode.Comment) : PostEvent
    data class Reply(val comment: CommentNode.Comment?) : PostEvent
    data class OpenMedia(val index: Int = 0) : PostEvent
    data class OpenSubreddit(val name: String) : PostEvent

    /** Tap an author: open their profile. */
    data class OpenUser(val username: String) : PostEvent
    data object MessageShown : PostEvent
    data object Back : PostEvent
}
