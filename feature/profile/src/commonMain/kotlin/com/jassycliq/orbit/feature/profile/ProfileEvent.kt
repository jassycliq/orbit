package com.jassycliq.orbit.feature.profile

import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UserComment
import com.jassycliq.orbit.core.model.VoteDirection
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface ProfileEvent : CircuitUiEvent {
    data object Refresh : ProfileEvent
    data object LoadMore : ProfileEvent
    data class SelectSection(val section: ProfileSection) : ProfileEvent
    data class ChangeSort(val sort: ProfileSort, val timeRange: TimeRange?) : ProfileEvent

    /** [inline] = the window has room for a detail pane, so show the post beside the list. */
    data class OpenPost(val post: Post, val inline: Boolean) : ProfileEvent
    data class OpenComment(val comment: UserComment, val inline: Boolean) : ProfileEvent
    data object ClosePostPane : ProfileEvent
    data class OpenMedia(val post: Post) : ProfileEvent
    data class OpenSubreddit(val name: String) : ProfileEvent
    data class Vote(val item: ProfileItem, val direction: VoteDirection) : ProfileEvent
    data class ToggleSave(val item: ProfileItem) : ProfileEvent
    data class ToggleHidden(val item: ProfileItem.PostItem) : ProfileEvent

    // Your own posts and comments: Edit, Mark NSFW / Spoiler, and Delete (asks first, then DeleteItem).
    data class EditItem(val item: ProfileItem) : ProfileEvent
    data class RequestDelete(val item: ProfileItem) : ProfileEvent
    data class DeleteItem(val item: ProfileItem) : ProfileEvent
    data class SetNsfw(val item: ProfileItem.PostItem, val nsfw: Boolean) : ProfileEvent
    data class SetSpoiler(val item: ProfileItem.PostItem, val spoiler: Boolean) : ProfileEvent

    // ••• menu on someone else's profile.
    data object ToggleFollow : ProfileEvent
    data object ToggleFriend : ProfileEvent

    /** Blocking asks first ([ProfileDialog.ConfirmBlock]); unblocking doesn't. */
    data object ToggleBlock : ProfileEvent
    data object ConfirmBlock : ProfileEvent
    data object ComposeMessage : ProfileEvent
    data class SendMessage(val subject: String, val text: String) : ProfileEvent
    data object DismissDialog : ProfileEvent

    // Friends list.
    data class OpenUser(val username: String) : ProfileEvent
    data class RemoveFriend(val username: String) : ProfileEvent

    // Saved categories.
    data class PickCategory(val key: String) : ProfileEvent
    data class AssignCategory(val key: String, val category: String?) : ProfileEvent
    data class DeleteCategory(val category: String) : ProfileEvent

    /** Filters the Saved list; null = All. */
    data class FilterCategory(val category: String?) : ProfileEvent
    data object SavedPromptShown : ProfileEvent

    /** A toast raised by the UI itself (e.g. "Link copied"). */
    data class ShowMessage(val text: String) : ProfileEvent

    /** Navigation emitted by the embedded post pane, forwarded to the app navigator. */
    data class PaneNavigation(val event: NavEvent) : ProfileEvent
    data object MessageShown : ProfileEvent
    data object Back : ProfileEvent
}
