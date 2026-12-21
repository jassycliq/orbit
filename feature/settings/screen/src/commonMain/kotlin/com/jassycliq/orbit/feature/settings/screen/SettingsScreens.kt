package com.jassycliq.orbit.feature.settings.screen

import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.slack.circuit.runtime.screen.Screen

@CommonParcelize
data object SettingsScreen : Screen

/** Bring-your-own keys for every service Orbit talks to. */
@CommonParcelize
data object ApiKeysScreen : Screen
