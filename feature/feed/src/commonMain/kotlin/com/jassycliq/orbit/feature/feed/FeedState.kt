package com.jassycliq.orbit.feature.feed

import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Post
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
    /** What the data source supports; hides sorts and actions it lacks. */
    val capabilities: SourceCapabilities = SourceCapabilities.All,
    val eventSink: (FeedEvent) -> Unit,
) : CircuitUiState
