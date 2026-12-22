package com.jassycliq.orbit.feature.communities

import com.jassycliq.orbit.core.model.AccountList
import com.jassycliq.orbit.core.model.CommunityList
import com.jassycliq.orbit.core.model.Multireddit
import com.jassycliq.orbit.core.model.SourceAccount
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.data.settings.DefaultFeed

internal val subscriptions = Fixtures.subreddits + listOf(
    Subreddit("aww", "Aww", 34_000_000, null, false, ""),
    Subreddit("pics", "Pics", 30_000_000, null, false, ""),
    Subreddit("3Dprinting", "3D Printing", 2_100_000, null, false, ""),
    Subreddit("worldnews", "World News", 40_000_000, null, false, ""),
)

private val accounts = listOf(
    SourceAccount(SourceKind.Lemmy, "lemmy.world", "compose_fan"),
    SourceAccount(SourceKind.PieFed, "piefed.social", "compose_fan"),
    SourceAccount(SourceKind.Reddit, "", "kotlin_coder"),
).let { AccountList(it, SourceKind.Reddit, active = it.last()) }

internal fun communitiesState(editing: Boolean = false, query: String = "", signedIn: Boolean = true, moderator: Boolean = false) = CommunitiesState(
    isReddit = true,
    query = query,
    accounts = if (signedIn) accounts else AccountList(source = SourceKind.Lemmy, instance = "lemmy.world"),
    favorites = if (signedIn) subscriptions.filter { it.name in setOf("Kotlin", "androiddev") } else emptyList(),
    favoriteNames = setOf("kotlin", "androiddev"),
    multireddits = if (signedIn) listOf(Multireddit("/user/me/m/tech/", "tech", listOf("Kotlin", "androiddev"))) else emptyList(),
    moderated = if (moderator) subscriptions.filter { it.name == "androiddev" } else emptyList(),
    sections = if (signedIn) CommunityList.sections(CommunityList.filter(subscriptions, query)) else emptyList(),
    isLoading = false,
    error = null,
    signedIn = signedIn,
    editing = editing,
    defaultFeed = DefaultFeed(),
    capabilities = SourceCapabilities.All,
    message = null,
    eventSink = {},
)
