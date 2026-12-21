package com.jassycliq.orbit.feature.feed

import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.runtime.CircuitUiState

data class FeedState(
    val title: String,
    val sort: FeedSort,
    val timeRange: TimeRange?,
    val posts: List<Post>,
    val isLoading: Boolean,
    val isRefreshing: Boolean,
    val isAppending: Boolean,
    val endReached: Boolean,
    val error: String?,
    val appearance: AppearanceSettings,
    /** The post shown in the detail pane on two-pane windows (tablets, unfolded foldables). */
    val selectedPost: PostScreen?,
    val canGoBack: Boolean,
    val message: String?,
    /** Set right after submitting a post; drives the "Posted!" banner. */
    val posted: PostScreen?,
    val eventSink: (FeedEvent) -> Unit,
) : CircuitUiState
