package com.jassycliq.orbit.feature.home.screen

import com.jassycliq.orbit.core.navigation.AccountFreeScreen
import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.slack.circuit.runtime.screen.Screen

/** Root of the app: the tab shell (Posts, Inbox, Search, Account, Settings). */
@CommonParcelize
data object HomeScreen : Screen, CommonParcelable, AccountFreeScreen
