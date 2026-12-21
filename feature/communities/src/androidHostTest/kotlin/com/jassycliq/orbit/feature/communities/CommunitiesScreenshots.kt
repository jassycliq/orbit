package com.jassycliq.orbit.feature.communities

import com.jassycliq.orbit.core.model.CommunityInfo
import com.jassycliq.orbit.core.model.CommunityList
import com.jassycliq.orbit.core.model.CommunityRule
import com.jassycliq.orbit.core.model.Multireddit
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import com.jassycliq.orbit.data.settings.DefaultFeed
import com.jassycliq.orbit.feature.communities.screen.CommunityInfoScreen
import org.junit.Test
import org.robolectric.annotation.Config

class CommunitiesScreenshots : ScreenshotTest() {
    private val subscriptions = Fixtures.subreddits + listOf(
        Subreddit("aww", "Aww", 34_000_000, null, false, ""),
        Subreddit("pics", "Pics", 30_000_000, null, false, ""),
        Subreddit("3Dprinting", "3D Printing", 2_100_000, null, false, ""),
        Subreddit("worldnews", "World News", 40_000_000, null, false, ""),
    )

    private fun list(editing: Boolean = false, query: String = "", signedIn: Boolean = true, moderator: Boolean = false) = CommunitiesState(
        isReddit = true,
        query = query,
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

    @Test
    fun subredditList() = snapshot("communities_list", content = { CommunitiesUi(list()) })

    @Test
    fun subredditListDark() = snapshot("communities_list_dark", dark = true, content = { CommunitiesUi(list()) })

    /** Apollo's Moderator section, for an account that moderates communities. */
    @Test
    fun moderatorSection() = snapshot("communities_moderator", content = { CommunitiesUi(list(moderator = true)) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun moderatorSectionTablet() = snapshot("communities_moderator_tablet", content = { CommunitiesUi(list(moderator = true)) })

    @Test
    fun editing() = snapshot("communities_editing", content = { CommunitiesUi(list(editing = true)) })

    @Test
    fun searching() = snapshot("communities_search", content = { CommunitiesUi(list(query = "an")) })

    @Test
    fun signedOut() = snapshot("communities_signed_out", content = { CommunitiesUi(list(signedIn = false)) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tablet() = snapshot("communities_list_tablet", content = { CommunitiesUi(list()) })

    private val info = CommunityInfo(
        community = Subreddit("Kotlin", "Kotlin", 456_789, null, false, "Discussion about Kotlin."),
        isSubscribed = true,
        sidebar = "## Welcome\n\nNews and discussion about **Kotlin**. See [the docs](https://kotlinlang.org).",
        activeUsers = 812,
        createdUtc = 1_300_000_000,
    )

    private fun about(section: CommunityInfoScreen.Section) = CommunityInfoState(
        name = "Kotlin",
        info = info,
        sections = CommunityInfoScreen.Section.entries,
        section = section,
        rules = listOf(CommunityRule("Be civil", "No personal attacks."), CommunityRule("Stay on topic", "Posts must be about Kotlin.")),
        moderators = listOf("alice", "bob"),
        isLoading = false,
        error = null,
        isFavorite = true,
        subscribing = false,
        signedIn = true,
        capabilities = SourceCapabilities.All,
        webUrl = "https://www.reddit.com/r/Kotlin",
        externalUrl = null,
        message = null,
        eventSink = {},
    )

    @Test
    fun sidebar() = snapshot("community_sidebar", content = { CommunityInfoUi(about(CommunityInfoScreen.Section.About)) })

    @Test
    fun rules() = snapshot("community_rules", content = { CommunityInfoUi(about(CommunityInfoScreen.Section.Rules)) })

    @Test
    fun switcher() = snapshot(
        "community_switcher",
        content = {
            CommunitySwitcherUi(
                CommunitySwitcherState(
                    query = "",
                    quick = subscriptions.take(2),
                    favoriteNames = setOf("androiddev", "kotlin"),
                    results = emptyList(),
                    isSearching = false,
                    eventSink = {},
                ),
            )
        },
    )

    @Test
    fun switcherTyping() = snapshot(
        "community_switcher_typing",
        content = {
            CommunitySwitcherUi(
                CommunitySwitcherState(
                    query = "kot",
                    quick = subscriptions.filter { it.name == "Kotlin" },
                    favoriteNames = setOf("kotlin"),
                    results = listOf(Subreddit("KotlinMultiplatform", "Kotlin Multiplatform", 20_000, null, false, "")),
                    isSearching = false,
                    eventSink = {},
                ),
            )
        },
    )
}
