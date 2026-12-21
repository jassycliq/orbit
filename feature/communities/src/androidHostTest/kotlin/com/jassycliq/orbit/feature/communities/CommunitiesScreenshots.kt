package com.jassycliq.orbit.feature.communities

import com.jassycliq.orbit.core.model.CommunityInfo
import com.jassycliq.orbit.core.model.CommunityRule
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import com.jassycliq.orbit.feature.communities.screen.CommunityInfoScreen
import org.junit.Test
import org.robolectric.annotation.Config

class CommunitiesScreenshots : ScreenshotTest() {
    @Test
    fun subredditList() = snapshot("communities_list", content = { CommunitiesUi(communitiesState()) })

    @Test
    fun subredditListDark() = snapshot("communities_list_dark", dark = true, content = { CommunitiesUi(communitiesState()) })

    /** Apollo's Moderator section, for an account that moderates communities. */
    @Test
    fun moderatorSection() = snapshot("communities_moderator", content = { CommunitiesUi(communitiesState(moderator = true)) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun moderatorSectionTablet() = snapshot("communities_moderator_tablet", content = { CommunitiesUi(communitiesState(moderator = true)) })

    @Test
    fun editing() = snapshot("communities_editing", content = { CommunitiesUi(communitiesState(editing = true)) })

    @Test
    fun searching() = snapshot("communities_search", content = { CommunitiesUi(communitiesState(query = "an")) })

    @Test
    fun signedOut() = snapshot("communities_signed_out", content = { CommunitiesUi(communitiesState(signedIn = false)) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tablet() = snapshot("communities_list_tablet", content = { CommunitiesUi(communitiesState()) })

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
