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

    /** Navigation emitted by the embedded post pane, forwarded to the app navigator. */
    data class PaneNavigation(val event: NavEvent) : ProfileEvent
    data object MessageShown : ProfileEvent
    data object Back : ProfileEvent
}
