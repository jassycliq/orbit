package com.jassycliq.orbit.feature.home

import com.jassycliq.orbit.feature.account.screen.AccountScreen
import com.jassycliq.orbit.feature.communities.screen.CommunitiesScreen
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.jassycliq.orbit.feature.home.resources.Res
import com.jassycliq.orbit.feature.home.resources.tab_inbox
import com.jassycliq.orbit.feature.home.resources.tab_posts
import com.jassycliq.orbit.feature.home.resources.tab_profile
import com.jassycliq.orbit.feature.home.resources.tab_search
import com.jassycliq.orbit.feature.home.resources.tab_settings
import com.jassycliq.orbit.feature.inbox.screen.InboxScreen
import com.jassycliq.orbit.feature.search.screen.SearchScreen
import com.jassycliq.orbit.feature.settings.screen.SettingsScreen
import com.slack.circuit.runtime.screen.Screen
import org.jetbrains.compose.resources.StringResource

/**
 * The tabs. [screen] is the tab's root; [sidePage] sits to its left, shown and hidden by swiping but not on the way
 * back. Screens that [opensBesideSidePage] picks open over the root when they're opened from the side page.
 */
enum class HomeTab(
    val label: StringResource,
    val screen: Screen,
    val sidePage: Screen? = null,
    val opensBesideSidePage: (Screen) -> Boolean = { false },
) {
    Posts(Res.string.tab_posts, FeedScreen(isDefaultFeed = true), sidePage = CommunitiesScreen, opensBesideSidePage = { it is FeedScreen }),
    Inbox(Res.string.tab_inbox, InboxScreen),
    Search(Res.string.tab_search, SearchScreen),
    Account(Res.string.tab_profile, AccountScreen),
    Settings(Res.string.tab_settings, SettingsScreen),
}
