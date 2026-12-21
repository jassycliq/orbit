package com.jassycliq.orbit.feature.communities

import com.jassycliq.orbit.feature.communities.screen.CommunityInfoScreen
import com.slack.circuit.runtime.CircuitUiEvent

sealed interface CommunityInfoEvent : CircuitUiEvent {
    data class SelectSection(val section: CommunityInfoScreen.Section) : CommunityInfoEvent
    data object ToggleSubscribe : CommunityInfoEvent
    data object ToggleFavorite : CommunityInfoEvent
    data object OpenFeed : CommunityInfoEvent
    data class OpenUser(val name: String) : CommunityInfoEvent
    data class OpenLink(val url: String) : CommunityInfoEvent
    data object ExternalLinkOpened : CommunityInfoEvent
    data object Retry : CommunityInfoEvent
    data object MessageShown : CommunityInfoEvent
    data object Back : CommunityInfoEvent
}
