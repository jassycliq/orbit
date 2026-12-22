package com.jassycliq.orbit.feature.post

import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.FlairTemplate
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.navigation.LinkedMediaKey
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface PostEvent : CircuitUiEvent {
    data object Refresh : PostEvent
    data class ChangeSort(val sort: CommentSort) : PostEvent

    /** The "N new comments" pill: bring in what was posted since the cached thread and go to the first one. */
    data object ShowWaitingComments : PostEvent
    data object WaitingCommentsShown : PostEvent

    /** Find in Comments: open the bar, search, step through matches (wrapping), close. */
    data object OpenFind : PostEvent
    data class FindQuery(val query: String) : PostEvent
    data object FindNext : PostEvent
    data object FindPrevious : PostEvent
    data object CloseFind : PostEvent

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

    /** Your own post's Mark/Unmark NSFW and Spoiler. */
    data class SetNsfw(val nsfw: Boolean) : PostEvent
    data class SetSpoiler(val spoiler: Boolean) : PostEvent

    /** Set Flair on your own post: load the community's templates, then pick one. */
    data object OpenFlairPicker : PostEvent
    data class PickFlair(val template: FlairTemplate) : PostEvent
    data object DismissFlairPicker : PostEvent

    /** A link tapped in rendered markdown; [fromSelfText] when it's in the post's own text. */
    data class OpenLink(val url: String, val fromSelfText: Boolean = false) : PostEvent
    data object ExternalLinkOpened : PostEvent
    data class OpenMedia(val index: Int = 0) : PostEvent

    /** Save the post's media to the gallery (all of an album's images). */
    data object SaveMedia : PostEvent

    /** Open media a comment or the self text links to; it flies out of [from], or just opens without one (blurred there). */
    data class OpenLinkedMedia(val media: Media, val from: LinkedMediaKey?, val fromSelfText: Boolean = false) : PostEvent
    data class SaveLinkedMedia(val media: Media) : PostEvent
    data class OpenSubreddit(val name: String) : PostEvent
    data object Crosspost : PostEvent

    /** Report a post or comment ([key] is its `ContentRef.key`), after the report dialog. */
    data class Report(val key: String, val reason: String) : PostEvent

    /** View All Replies: open [comment] as its own thread (context view without parents). */
    data class ViewReplies(val comment: CommentNode.Comment) : PostEvent

    /** A link or text went to the clipboard: confirm it. */
    data object Copied : PostEvent

    /** Share as Image couldn't render or hand off the image. */
    data object ShareImageFailed : PostEvent

    /** Tap an author: open their profile. */
    data class OpenUser(val username: String) : PostEvent
    /** "Saved!" toast → Category: pick, assign, or delete a saved category. */
    data class PickCategory(val key: String) : PostEvent
    data class AssignCategory(val key: String, val category: String?) : PostEvent
    data class DeleteCategory(val category: String) : PostEvent
    data object DismissCategoryPicker : PostEvent
    data object SavedPromptShown : PostEvent
    data object MessageShown : PostEvent
    data object Back : PostEvent
}
