package com.jassycliq.orbit.feature.communities.screen

import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.slack.circuit.runtime.screen.Screen

/**
 * Apollo's subreddit list, the root of the Posts tab: Home, Popular and All, then Favorites, Multireddits and
 * your subscriptions A-Z. The default feed ("Default Reddit to Load") is pushed over it at launch.
 */
@CommonParcelize
data object CommunitiesScreen : Screen, CommonParcelable

/**
 * The Jump Bar: a quick feed switcher with Favorites and type-ahead, shown in a sheet from the feed's title or a
 * long-press on the Posts tab. It reports the pick as a `goTo(FeedScreen)` and closing as a `pop()`, so the host
 * decides where the feed opens.
 */
@CommonParcelize
data object CommunitySwitcherScreen : Screen, CommonParcelable

/** A community's about page (header, Subscribe/Favorite, sidebar), opened on [section]. */
@CommonParcelize
data class CommunityInfoScreen(
    val name: String,
    val section: Section = Section.About,
) : Screen, CommonParcelable {
    enum class Section { About, Rules, Moderators }
}
