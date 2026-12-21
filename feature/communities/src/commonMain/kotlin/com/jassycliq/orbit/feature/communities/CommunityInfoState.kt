package com.jassycliq.orbit.feature.communities

import com.jassycliq.orbit.core.model.CommunityInfo
import com.jassycliq.orbit.core.model.CommunityRule
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.feature.communities.screen.CommunityInfoScreen
import com.slack.circuit.runtime.CircuitUiState

data class CommunityInfoState(
    val name: String,
    val info: CommunityInfo?,
    /** The tabs this source has (About always; Rules and Moderators where offered). */
    val sections: List<CommunityInfoScreen.Section>,
    val section: CommunityInfoScreen.Section,
    /** Null while loading (or when the source has no rules list). */
    val rules: List<CommunityRule>?,
    val moderators: List<String>?,
    val isLoading: Boolean,
    val error: String?,
    val isFavorite: Boolean,
    /** Subscribe/Unsubscribe is waiting on the source. */
    val subscribing: Boolean,
    val signedIn: Boolean,
    val capabilities: SourceCapabilities,
    /** The community on the web, for Share. */
    val webUrl: String,
    /** A tapped sidebar link that goes to the browser. */
    val externalUrl: String?,
    val message: String?,
    val eventSink: (CommunityInfoEvent) -> Unit,
) : CircuitUiState
