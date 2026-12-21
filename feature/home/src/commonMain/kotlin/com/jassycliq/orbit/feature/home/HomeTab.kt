package com.jassycliq.orbit.feature.home

import com.jassycliq.orbit.feature.account.screen.AccountScreen
import com.jassycliq.orbit.feature.communities.screen.CommunitiesScreen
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

enum class HomeTab(val label: StringResource, val screen: Screen) {
    // The subreddit list; it pushes the default feed over itself at launch.
    Posts(Res.string.tab_posts, CommunitiesScreen),
    Inbox(Res.string.tab_inbox, InboxScreen),
    Search(Res.string.tab_search, SearchScreen),
    Account(Res.string.tab_profile, AccountScreen),
    Settings(Res.string.tab_settings, SettingsScreen),
}
