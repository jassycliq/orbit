package com.jassycliq.orbit.feature.home

import com.jassycliq.orbit.feature.account.screen.AccountScreen
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.jassycliq.orbit.feature.inbox.screen.InboxScreen
import com.jassycliq.orbit.feature.search.screen.SearchScreen
import com.jassycliq.orbit.feature.settings.screen.SettingsScreen
import com.slack.circuit.runtime.screen.Screen

enum class HomeTab(val label: String, val screen: Screen) {
    Posts("Posts", FeedScreen(subreddit = null, isTabRoot = true)),
    Inbox("Inbox", InboxScreen),
    Search("Search", SearchScreen),
    Account("Account", AccountScreen),
    Settings("Settings", SettingsScreen),
}
