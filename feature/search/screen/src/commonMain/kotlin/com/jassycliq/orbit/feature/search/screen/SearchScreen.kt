package com.jassycliq.orbit.feature.search.screen

import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.slack.circuit.runtime.screen.Screen

/** Subreddit search + the signed-in user's subscriptions. */
@CommonParcelize
data object SearchScreen : Screen, CommonParcelable
