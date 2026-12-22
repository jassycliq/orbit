package com.jassycliq.orbit.feature.account.screen

import com.jassycliq.orbit.core.navigation.AccountFreeScreen
import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.slack.circuit.runtime.screen.Screen

@CommonParcelize
data object AccountScreen : Screen, CommonParcelable

/** Signs in to another account on any service, or starts browsing a service without one. */
@CommonParcelize
data object AddAccountScreen : Screen, CommonParcelable, AccountFreeScreen
