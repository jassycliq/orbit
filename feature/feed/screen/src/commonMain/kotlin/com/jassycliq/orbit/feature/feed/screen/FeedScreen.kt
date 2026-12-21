package com.jassycliq.orbit.feature.feed.screen

import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.slack.circuit.runtime.screen.Screen

/**
 * A post feed. [subreddit] null = front page; also accepts "all", "popular", or "a+b" multis. [title] names a
 * multireddit (otherwise the title comes from [subreddit]).
 */
@CommonParcelize
data class FeedScreen(
    val subreddit: String? = null,
    val title: String? = null,
) : Screen, CommonParcelable
