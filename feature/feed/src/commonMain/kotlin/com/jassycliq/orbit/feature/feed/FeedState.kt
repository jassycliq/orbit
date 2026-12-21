package com.jassycliq.orbit.feature.feed

import com.jassycliq.orbit.core.designsystem.components.FlairPicker
import com.jassycliq.orbit.core.model.CommunityInfo
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Multireddit
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.SourceRequirement
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.runtime.CircuitUiState

data class FeedState(
    val title: String,
    val sort: FeedSort,
    val timeRange: TimeRange?,
    /** Loaded posts minus filtered and hidden ones, with optimistic edits applied. */
    val posts: List<Post>,
    val isLoading: Boolean,
    val isRefreshing: Boolean,
    val isAppending: Boolean,
    val endReached: Boolean,
    val error: String?,
    /** Why [posts] is empty, once it is; null while it has posts. */
    val emptyReason: FeedEmptyReason? = null,
    /** Home has no subscriptions to show (Lemmy, PieFed), so it shows All; the feed says why. */
    val homeShowsAll: Boolean = false,
    /** Set when the feed can't load until this data source's keys are added (Settings › API keys). */
    val missingKeyFor: String? = null,
    /** What that source is missing: a key, or which server to use. */
    val missingRequirement: SourceRequirement = SourceRequirement.ClientId,
    val appearance: AppearanceSettings,
    /** This feed's post size ("Post Size Per Subreddit", falling back to the app-wide default). */
    val layout: PostLayout,
    val feedSettings: FeedSettings,
    /** Ids of posts you've read, for dimming them. */
    val readIds: Set<String>,
    /** True when the feed has read posts that Hide Read would remove. */
    val hasReadPosts: Boolean,
    /** The single subreddit this feed shows, when it is one (not Home, All, Popular or a multi). */
    val subreddit: String?,
    /** Whether this feed applies filtered subreddits (r/all and r/popular), so posts offer "Filter r/x". */
    val canFilterSubreddits: Boolean,
    /** The post shown in the detail pane on two-pane windows (tablets, unfolded foldables). */
    val selectedPost: PostScreen?,
    /** False on the default feed, the Posts tab's root: its bar opens the community list instead of going back. */
    val canGoBack: Boolean,
    val message: String?,
    /** Set right after submitting a post; drives the "Posted!" banner. */
    val posted: PostScreen?,
    /** Key (`ContentRef.key`) of a post just saved: show the "Saved!" toast with its Category button. */
    val savedPrompt: String?,
    /** Key of the saved post whose category is being picked. */
    val categoryPicker: String?,
    val categories: List<String>,
    val categoryOf: Map<String, String>,
    /** The single community's about page (header, Subscribe), once loaded; null on Home/Popular/All/multis. */
    val community: CommunityInfo? = null,
    val isFavorite: Boolean = false,
    /** Subscribe/Unsubscribe is waiting on the source. */
    val subscribing: Boolean = false,
    val signedIn: Boolean = false,
    /** The signed-in username, so your own posts get Edit, Delete and Mark NSFW / Spoiler. */
    val username: String? = null,
    /** Set Flair / Set User Flair, while its sheet is open. */
    val flairPicker: FlairPicker? = null,
    /** Popular or All, where "Exclude Subscriptions" applies. */
    val isAggregate: Boolean = false,
    /** The multireddits to add this community to, while that picker is open. */
    val multiredditPicker: List<Multireddit>? = null,
    /** The Jump Bar sheet (tap the title) is open. */
    val showSwitcher: Boolean = false,
    /** This community on the web, for Share. */
    val webUrl: String? = null,
    /** What the data source supports; hides sorts and actions it lacks. */
    val capabilities: SourceCapabilities = SourceCapabilities.All,
    /** The in-feed search field, while it is open (Apollo's feed search). */
    val search: FeedSearch? = null,
    val eventSink: (FeedEvent) -> Unit,
) : CircuitUiState

/**
 * In-feed search: [text] is what's in the field, [query] the search the feed is showing (null = still the plain
 * feed, until the field is submitted). [canClose] is false on the Search tab's results, which are only a search.
 */
data class FeedSearch(
    val text: String,
    val query: String?,
    val sort: SearchSort,
    val timeRange: TimeRange?,
    val canClose: Boolean = true,
)

/** Why a feed shows no posts, so its empty state can say the real reason. */
enum class FeedEmptyReason {
    /** The source returned nothing. */
    NoPosts,

    /** What loaded was all hidden or filtered; the next pages are loading. */
    LookingFurther,

    /** What loaded was all hidden or filtered, and there's nothing more to try. */
    Filtered,
}
