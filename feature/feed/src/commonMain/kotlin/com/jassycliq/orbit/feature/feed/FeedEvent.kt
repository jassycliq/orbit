package com.jassycliq.orbit.feature.feed

import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.feature.media.screen.MediaOrigin
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface FeedEvent : CircuitUiEvent {
    data object Refresh : FeedEvent
    data object LoadMore : FeedEvent
    data object OpenApiKeys : FeedEvent
    data class ChangeSort(val sort: FeedSort, val timeRange: TimeRange?) : FeedEvent

    /** [inline] = the window has room for a detail pane, so show the post beside the feed. */
    data class OpenPost(val post: Post, val inline: Boolean) : FeedEvent
    data object ClosePostPane : FeedEvent
    /** [origin] is the tapped thumbnail, which the viewer zooms out of. */
    data class OpenMedia(val post: Post, val index: Int = 0, val origin: MediaOrigin? = null) : FeedEvent
    data class OpenSubreddit(val name: String) : FeedEvent
    data class Crosspost(val post: Post) : FeedEvent
    data class Vote(val post: Post, val direction: VoteDirection) : FeedEvent
    data class ToggleSave(val post: Post) : FeedEvent
    data class Reply(val post: Post) : FeedEvent

    /** Mark Read on Scroll: the first visible row moved from [fromIndex] to [toIndex]. */
    data class ScrolledPast(val fromIndex: Int, val toIndex: Int) : FeedEvent

    /** Hide Read Posts (floating button or the feed's ••• menu). */
    data object HideRead : FeedEvent
    data class Hide(val post: Post) : FeedEvent
    data class HidePostsAbove(val post: Post) : FeedEvent

    /** Sets this feed's post size (Post Size Per Subreddit). */
    data class SetLayout(val layout: PostLayout) : FeedEvent

    /** Adds or removes [subreddit] from the subreddits filtered out of r/all and r/popular. */
    data class SetSubredditFiltered(val subreddit: String, val filtered: Boolean) : FeedEvent

    /** "Saved!" toast → Category: pick, assign, or delete a saved category. */
    data class PickCategory(val fullname: String) : FeedEvent
    data class AssignCategory(val fullname: String, val category: String?) : FeedEvent
    data class DeleteCategory(val category: String) : FeedEvent
    data object DismissCategoryPicker : FeedEvent
    data object SavedPromptShown : FeedEvent

    /** Opens the composer for a new post in this feed's subreddit (blank on Home/All/Popular). */
    data object NewPost : FeedEvent

    /** "Posted!" banner: open the post that was just submitted, or dismiss the banner. */
    data object OpenPosted : FeedEvent
    data object PostedShown : FeedEvent

    /** Navigation emitted by the embedded post pane, forwarded to the app navigator. */
    data class PaneNavigation(val event: NavEvent) : FeedEvent
    data object MessageShown : FeedEvent
    data object Back : FeedEvent
}
