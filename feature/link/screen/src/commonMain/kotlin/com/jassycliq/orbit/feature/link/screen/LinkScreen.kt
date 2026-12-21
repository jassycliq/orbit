package com.jassycliq.orbit.feature.link.screen

import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.slack.circuit.runtime.screen.Screen

/**
 * A Reddit link that has to be looked up before Orbit knows where it goes (share links). Shows a spinner,
 * then replaces itself with the real destination, or offers the browser when Reddit won't say.
 */
@CommonParcelize
data class LinkScreen(val url: String) : Screen, CommonParcelable
