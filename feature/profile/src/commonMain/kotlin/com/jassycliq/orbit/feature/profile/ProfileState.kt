package com.jassycliq.orbit.feature.profile

import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.slack.circuit.runtime.CircuitUiState

data class ProfileState(
    val username: String,
    /** Null until the `about` call returns (or if it failed: the lists still load). */
    val profile: UserProfile?,
    val isSelf: Boolean,
    val sections: List<ProfileSection>,
    val section: ProfileSection,
    val sort: ProfileSort,
    val timeRange: TimeRange?,
    val items: List<ProfileItem>,
    val isLoading: Boolean,
    val isRefreshing: Boolean,
    val isAppending: Boolean,
    val endReached: Boolean,
    val error: String?,
    val appearance: AppearanceSettings,
    /** The post shown in the detail pane on two-pane windows. */
    val selectedPost: PostScreen?,
    val message: String?,
    val eventSink: (ProfileEvent) -> Unit,
) : CircuitUiState
