package com.jassycliq.orbit.feature.profile

import com.jassycliq.orbit.core.model.Friend
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.SourceCapabilities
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
    val isSignedIn: Boolean = false,
    /** The signed-in username: rows by it get Edit, Delete and Mark NSFW / Spoiler. */
    val me: String? = null,
    /** Your friends, on the Friends section of your own profile. */
    val friends: List<Friend> = emptyList(),
    /** Saved categories A-Z, and which saved item is in which. */
    val categories: List<String> = emptyList(),
    val categoryOf: Map<String, String> = emptyMap(),
    /** The Saved list's category filter; null = All. */
    val categoryFilter: String? = null,
    /** Key (`ContentRef.key`) of an item just saved: show the "Saved!" toast with its Category button. */
    val savedPrompt: String? = null,
    val dialog: ProfileDialog? = null,
    /** What the data source supports; hides sorts and actions it lacks. */
    val capabilities: SourceCapabilities = SourceCapabilities.All,
    /** The profile on the source's website, for Share and Open in browser. */
    val webUrl: String = "",
    val eventSink: (ProfileEvent) -> Unit,
) : CircuitUiState
