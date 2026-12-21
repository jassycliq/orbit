package com.jassycliq.orbit.feature.feed.screen

import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.slack.circuit.runtime.screen.Screen

/**
 * A post feed. [subreddit] null = front page; also accepts "all", "popular", or "a+b" multis. [title] names a
 * multireddit (otherwise the title comes from [subreddit]). With [query] it opens as post search results instead
 * (inside [subreddit], or across the source when it is null, "all" or "popular"): the Search tab's post results.
 */
@CommonParcelize
data class FeedScreen(
    val subreddit: String? = null,
    val title: String? = null,
    val query: String? = null,
) : Screen, CommonParcelable
