package com.jassycliq.orbit.feature.feed.screen

import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.slack.circuit.runtime.screen.Screen

/** A post feed. [subreddit] null = front page; also accepts "all", "popular", or "a+b" multis. */
@CommonParcelize
data class FeedScreen(
    val subreddit: String? = null,
    /** True when hosted as the Posts tab (no back button). */
    val isTabRoot: Boolean = false,
) : Screen, CommonParcelable
