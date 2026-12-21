package com.jassycliq.orbit.feature.settings

import com.slack.circuit.runtime.CircuitUiEvent

sealed interface SettingsCategoryEvent : CircuitUiEvent {
    data object Back : SettingsCategoryEvent
    data class Change(val change: SettingsChange) : SettingsCategoryEvent
    data object CheckForUpdates : SettingsCategoryEvent
    data object OpenBlockedUsers : SettingsCategoryEvent
}
