package com.jassycliq.orbit.feature.profile.screen

import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.slack.circuit.runtime.screen.Screen

/** A user's profile page, opened on [section]. Your own profile adds the Saved, Upvoted and Hidden lists. */
@CommonParcelize
data class ProfileScreen(
    val username: String,
    val section: ProfileSection = ProfileSection.Overview,
) : Screen, CommonParcelable
