package com.jassycliq.orbit.feature.post

import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.VoteDirection
import com.slack.circuit.runtime.CircuitUiEvent
import com.jassycliq.orbit.feature.media.screen.MediaOrigin

sealed interface PostEvent : CircuitUiEvent {
    data object Refresh : PostEvent
    data class ChangeSort(val sort: CommentSort) : PostEvent

    /** Tap a comment: collapse/expand its subtree. */
    data class ToggleCollapse(val commentId: String) : PostEvent

    /** Collapse the whole top-level thread this comment belongs to. */
    data class CollapseToTop(val topLevelId: String) : PostEvent
    /** The post menu's Collapse / Expand Child Comments: every top-level thread at once. */
    data object ToggleCollapseAll : PostEvent

    /** Context view: show the parents above the linked comment. */
    data object LoadParents : PostEvent

    /** Context view: leave the isolated thread for the whole post. */
    data object ViewAllComments : PostEvent
    data class LoadMore(val more: CommentNode.More) : PostEvent
    data class VotePost(val direction: VoteDirection) : PostEvent
    data object ToggleSavePost : PostEvent
    data class VoteComment(val comment: CommentNode.Comment, val direction: VoteDirection) : PostEvent
    data class ToggleSaveComment(val comment: CommentNode.Comment) : PostEvent

    /** Opens the composer; [comment] null = reply to the post. */
    data class Reply(val comment: CommentNode.Comment?) : PostEvent
    data class EditComment(val comment: CommentNode.Comment) : PostEvent

    /** Sent after the user confirmed the delete dialog. */
    data class DeleteComment(val comment: CommentNode.Comment) : PostEvent
    data object EditPost : PostEvent
    data object DeletePost : PostEvent

    /** A link tapped in rendered markdown. */
    data class OpenLink(val url: String) : PostEvent
    data object ExternalLinkOpened : PostEvent
    /** [origin] is the tapped header media, which the viewer zooms out of. */
    data class OpenMedia(val index: Int = 0, val origin: MediaOrigin? = null) : PostEvent
    data class OpenSubreddit(val name: String) : PostEvent
    data object Crosspost : PostEvent

    /** Tap an author: open their profile. */
    data class OpenUser(val username: String) : PostEvent
    /** "Saved!" toast → Category: pick, assign, or delete a saved category. */
    data class PickCategory(val fullname: String) : PostEvent
    data class AssignCategory(val fullname: String, val category: String?) : PostEvent
    data class DeleteCategory(val category: String) : PostEvent
    data object DismissCategoryPicker : PostEvent
    data object SavedPromptShown : PostEvent
    data object MessageShown : PostEvent
    data object Back : PostEvent
}
