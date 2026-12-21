package com.jassycliq.orbit.feature.feed

import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Multireddit
import com.jassycliq.orbit.core.model.FlairTemplate
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.feature.communities.screen.CommunityInfoScreen
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.screen.Screen

sealed interface FeedEvent : CircuitUiEvent {
    data object Refresh : FeedEvent
    data object LoadMore : FeedEvent
    data object OpenApiKeys : FeedEvent
    data class ChangeSort(val sort: FeedSort, val timeRange: TimeRange?) : FeedEvent

    // In-feed search.
    data object OpenSearch : FeedEvent
    data class SearchTextChanged(val text: String) : FeedEvent
    data object SubmitSearch : FeedEvent

    /** Closes the field and goes back to the plain feed. */
    data object CloseSearch : FeedEvent
    data class ChangeSearchSort(val sort: SearchSort, val timeRange: TimeRange?) : FeedEvent

    /** [inline] = the window has room for a detail pane, so show the post beside the feed. */
    data class OpenPost(val post: Post, val inline: Boolean) : FeedEvent
    data object ClosePostPane : FeedEvent
    data class OpenMedia(val post: Post, val index: Int = 0) : FeedEvent
    data class OpenSubreddit(val name: String) : FeedEvent
    data class Crosspost(val post: Post) : FeedEvent
    data class Vote(val post: Post, val direction: VoteDirection) : FeedEvent
    data class ToggleSave(val post: Post) : FeedEvent
    data class Reply(val post: Post) : FeedEvent

    // Your own post's ••• rows: Edit (text posts), Mark NSFW / Spoiler, and Delete (after its dialog).
    data class EditPost(val post: Post) : FeedEvent
    data class DeletePost(val post: Post) : FeedEvent
    data class SetNsfw(val post: Post, val nsfw: Boolean) : FeedEvent
    data class SetSpoiler(val post: Post, val spoiler: Boolean) : FeedEvent

    /** Set Flair on your own post, or Set User Flair (post null) in this community: load the templates. */
    data class OpenFlairPicker(val post: Post?) : FeedEvent
    data class PickFlair(val template: FlairTemplate) : FeedEvent
    data object DismissFlairPicker : FeedEvent

    /** Author in a post's menu: open their profile. */
    data class OpenUser(val username: String) : FeedEvent

    /** Sent after the report dialog: report [post] to its community's moderators. */
    data class Report(val post: Post, val reason: String) : FeedEvent

    /** A link or text went to the clipboard (Copy, or a desktop share): confirm it. */
    data object Copied : FeedEvent

    /** Save the post's media to the gallery (every image of a gallery or album). */
    data class SaveMedia(val post: Post) : FeedEvent

    /** Share as Image couldn't render or hand off the image. */
    data object ShareImageFailed : FeedEvent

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
    data class PickCategory(val key: String) : FeedEvent
    data class AssignCategory(val key: String, val category: String?) : FeedEvent
    data class DeleteCategory(val category: String) : FeedEvent
    data object DismissCategoryPicker : FeedEvent
    data object SavedPromptShown : FeedEvent

    // The community ••• menu and header.
    data object ToggleSubscribe : FeedEvent
    data object ToggleFavorite : FeedEvent
    data class OpenCommunityInfo(val section: CommunityInfoScreen.Section) : FeedEvent
    data object PickMultireddit : FeedEvent
    data class AddToMultireddit(val multireddit: Multireddit) : FeedEvent
    data object DismissMultiredditPicker : FeedEvent

    /** "Exclude Subscriptions" on Popular/All (the same setting as Settings › Posts). */
    data class SetExcludeSubscriptions(val exclude: Boolean) : FeedEvent

    /** The Jump Bar: tap the title to open it; it closes with the feed it picked, if any. */
    data object OpenSwitcher : FeedEvent
    data class SwitcherClosed(val picked: Screen?) : FeedEvent

    /** Opens the composer for a new post in this feed's subreddit (blank on Home/All/Popular). */
    data object NewPost : FeedEvent

    /** "Posted!" banner: open the post that was just submitted, or dismiss the banner. */
    data object OpenPosted : FeedEvent
    data object PostedShown : FeedEvent

    /** Navigation emitted by the embedded post pane, forwarded to the app navigator. */
    data class PaneNavigation(val event: NavEvent) : FeedEvent
    data object MessageShown : FeedEvent
    data object Back : FeedEvent

    /** Shows the community list, the page beside the default feed. */
    data object OpenCommunities : FeedEvent
}
