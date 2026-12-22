package com.jassycliq.orbit.feature.feed

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.jassycliq.orbit.core.model.CommunityInfo
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.SourceRequirement
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.LARGEST_FONT_SCALE
import com.jassycliq.orbit.core.screenshots.ROW_WIDTHS_WINDOW
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import com.jassycliq.orbit.core.screenshots.widthsSnapshot
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.PostLayout
import com.jassycliq.orbit.data.settings.RowSide
import com.jassycliq.orbit.data.settings.ThumbnailSize
import org.junit.Test
import org.robolectric.annotation.Config

class FeedScreenshots : ScreenshotTest() {
    private fun feed(
        posts: List<Post> = Fixtures.posts,
        layout: PostLayout = PostLayout.Large,
        isLoading: Boolean = false,
        error: String? = null,
        missingKeyFor: String? = null,
        missingRequirement: SourceRequirement = SourceRequirement.ClientId,
        appearance: AppearanceSettings = AppearanceSettings(postLayout = layout),
    ) = FeedState(
        title = "Home",
        sort = FeedSort.Best,
        timeRange = null,
        posts = posts,
        isLoading = isLoading,
        isRefreshing = false,
        isAppending = false,
        endReached = false,
        error = error,
        missingKeyFor = missingKeyFor,
        missingRequirement = missingRequirement,
        appearance = appearance,
        layout = layout,
        feedSettings = FeedSettings(),
        readIds = setOf("a4"),
        hasReadPosts = true,
        subreddit = null,
        canFilterSubreddits = false,
        selectedPost = null,
        canGoBack = false,
        message = null,
        posted = null,
        savedPrompt = null,
        categoryPicker = null,
        categories = emptyList(),
        categoryOf = emptyMap(),
        eventSink = {},
    )

    @Test
    fun large() = snapshot("feed_large", content = { FeedUi(feed()) })

    // A RedGIFs post whose source sent no thumbnail (PieFed) still gets a tile to show its host's cover and to tap.
    private val hostedWithoutThumbnail = Fixtures.posts.map {
        if (it.id == "a3") it.copy(media = Media.Hosted("https://www.redgifs.com/watch/cat", MediaHost.RedGifs, "cat", previewUrl = null, width = 0, height = 0)) else it
    }

    @Test
    fun compactHostedWithoutThumbnail() = snapshot("feed_compact_hosted", content = { FeedUi(feed(hostedWithoutThumbnail, PostLayout.Compact)) })

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun compactHostedWithoutThumbnailFoldable() = snapshot("feed_compact_hosted_foldable", content = { FeedUi(feed(hostedWithoutThumbnail, PostLayout.Compact)) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun compactHostedWithoutThumbnailTablet() = snapshot("feed_compact_hosted_tablet", content = { FeedUi(feed(hostedWithoutThumbnail, PostLayout.Compact)) })

    /** In-feed search: the field under the bar, results in the list and the search sort in the subtitle. */
    @Test
    fun searchResults() = snapshot("feed_search_results", content = { FeedUi(searching()) })

    @Test
    fun searchNoResults() = snapshot("feed_search_empty", content = { FeedUi(searching().copy(posts = emptyList())) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun searchResultsTablet() = snapshot("feed_search_results_tablet", content = { FeedUi(searching()) })

    private fun searching() = feed().copy(
        title = "r/Kotlin",
        subreddit = "Kotlin",
        canGoBack = true,
        search = FeedSearch(text = "compose", query = "compose", sort = SearchSort.Relevance, timeRange = TimeRange.Year),
    )

    @Test
    fun subredditHeader() = snapshot(
        "feed_subreddit_header",
        content = {
            FeedUi(
                feed().copy(
                    title = "r/Kotlin",
                    subreddit = "Kotlin",
                    canGoBack = true,
                    signedIn = true,
                    isFavorite = true,
                    community = CommunityInfo(Fixtures.subreddits[1], isSubscribed = false, sidebar = "", activeUsers = 812),
                ),
            )
        },
    )

    @Test
    fun largeDark() = snapshot("feed_large_dark", dark = true, content = { FeedUi(feed()) })

    @Test
    fun largePureBlack() = snapshot("feed_large_pure_black", dark = true, pureBlack = true, content = { FeedUi(feed()) })

    /** No Reddit client ID yet: the shared "needs an API key" state, pointing to Settings › API keys. */
    @Test
    fun missingKey() = snapshot(
        "feed_missing_key",
        content = { FeedUi(feed(posts = emptyList(), missingKeyFor = "Reddit", error = "Add a Reddit client ID in Settings › API keys to use Reddit.")) },
    )

    /** Lemmy picked but no instance entered yet: the same shared state, asking which server to use. */
    @Test
    fun missingInstance() = snapshot(
        "feed_missing_instance",
        content = { FeedUi(feed(posts = emptyList(), missingKeyFor = "Lemmy", missingRequirement = SourceRequirement.InstanceUrl, error = "Pick a Lemmy instance.")) },
    )

    /** Everything hidden or filtered: the shared empty state, with Refresh. */
    @Test
    fun empty() = snapshot("feed_empty", content = { FeedUi(feed(posts = emptyList()).copy(emptyReason = FeedEmptyReason.Filtered)) })

    /** The source sent no posts at all: says so, instead of blaming hides and filters. */
    @Test
    fun noPosts() = snapshot("feed_no_posts", content = { FeedUi(feed(posts = emptyList()).copy(emptyReason = FeedEmptyReason.NoPosts)) })

    /** A Lemmy or PieFed account with no subscriptions: Home shows All, with a note saying why. */
    @Test
    fun homeShowsAll() = snapshot("feed_home_shows_all", content = { FeedUi(feed().copy(homeShowsAll = true)) })

    @Test
    fun compact() = snapshot("feed_compact", content = { FeedUi(feed(layout = PostLayout.Compact)) })

    /** Compact rows from a phone's width down to a split screen's: details move to a second line whole, never inside a word. */
    @Test
    @Config(qualifiers = ROW_WIDTHS_WINDOW)
    fun compactWidths() = widthsSnapshot("feed_compact_widths", rows = { Rows(PostLayout.Compact) })

    @Test
    @Config(qualifiers = ROW_WIDTHS_WINDOW)
    fun compactWidthsLargestFont() = widthsSnapshot("feed_compact_widths_font_200", fontScale = LARGEST_FONT_SCALE, rows = { Rows(PostLayout.Compact, Fixtures.longNamePosts.take(2)) })

    /** Large cards at the same widths: the votes and ••• go below the details when the two don't fit side by side. */
    @Test
    @Config(qualifiers = ROW_WIDTHS_WINDOW)
    fun largeWidths() = widthsSnapshot("feed_large_widths", rows = { Rows(PostLayout.Large) })

    @Test
    @Config(qualifiers = ROW_WIDTHS_WINDOW)
    fun largeWidthsLargestFont() = widthsSnapshot("feed_large_widths_font_200", fontScale = LARGEST_FONT_SCALE, rows = { Rows(PostLayout.Large, Fixtures.longNamePosts.take(2)) })

    @Composable
    private fun Rows(layout: PostLayout, posts: List<Post> = Fixtures.longNamePosts) {
        val playback = remember { FeedPlayback(mutableStateOf(null), mutableStateOf(null), showProgress = false, autoplay = false) }
        posts.forEachIndexed { index, post ->
            PostRow(
                // All but one with media, so the details have a thumbnail beside them.
                post = if (index == 3) post else post.copy(media = Media.Image("https://example.com/${post.id}.jpg", 1200, 900)),
                appearance = AppearanceSettings(postLayout = layout),
                layout = layout,
                isRead = false,
                canFilterSubreddit = false,
                playback = playback,
                selected = false,
                twoPane = false,
                onEvent = {},
            )
        }
    }

    /** 200% font size: titles and metadata wrap, and the vote and ••• buttons keep their size. */
    @Test
    fun largeLargestFont() = snapshot("feed_large_font_200", fontScale = LARGEST_FONT_SCALE, content = { FeedUi(feed()) })

    @Test
    fun compactLargestFont() = snapshot("feed_compact_font_200", fontScale = LARGEST_FONT_SCALE, content = { FeedUi(feed(layout = PostLayout.Compact)) })

    @Test
    fun error() = snapshot(
        "feed_error",
        content = { FeedUi(feed(posts = emptyList(), error = "Couldn't reach Reddit. Check your connection.")) },
    )

    /**
     * The info row's % upvoted and edited pencil, a three-image gallery mosaic, and a blurred NSFW image with its
     * "tap to show" pill.
     */
    @Test
    fun largeDetails() = snapshot("feed_large_details", content = { FeedUi(feed(posts = detailPosts)) })

    /** Compact Posts options: large thumbnails on the right, a text icon for self posts, vote buttons on the left. */
    @Test
    fun compactOptions() = snapshot("feed_compact_options", content = { FeedUi(feed(posts = detailPosts + Fixtures.posts, layout = PostLayout.Compact, appearance = compactOptions)) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun compactOptionsTablet() = snapshot("feed_compact_options_tablet", content = { FeedUi(feed(posts = detailPosts + Fixtures.posts, layout = PostLayout.Compact, appearance = compactOptions)) })

    private val compactOptions = AppearanceSettings(
        postLayout = PostLayout.Compact,
        compactThumbnailSize = ThumbnailSize.Large,
        compactThumbnailSide = RowSide.Right,
        compactSelfThumbnails = true,
        compactVoteButtons = true,
        compactVoteSide = RowSide.Left,
    )

    private val detailPosts = listOf(
        Fixtures.post(id = "d1", title = "Three shots from this morning's launch", subreddit = "space", score = 15_204, comments = 431, hours = 2)
            .copy(
                upvoteRatio = 0.97f,
                media = Media.Gallery(List(5) { Media.Image("https://example.com/$it.jpg", 1200, 900) }),
            ),
        Fixtures.post(id = "d2", title = "Edit: the fix was a missing keep rule", score = 88, comments = 12, hours = 6, selfText = "R8 stripped the serializer.")
            .copy(upvoteRatio = 0.81f, editedUtcSeconds = Fixtures.post(id = "x", title = "", hours = 1).createdUtcSeconds),
        Fixtures.post(id = "d3", title = "Marked NSFW: blurred until you tap it", subreddit = "pics", isNsfw = true, hours = 9)
            .copy(media = Media.Image("https://example.com/n.jpg", 1200, 800), upvoteRatio = 0.64f),
    )

    /** Expanded width: list beside the empty detail pane, like Apollo's iPad split view. */
    @Test
    @Config(qualifiers = Devices.TABLET)
    fun tablet() = snapshot("feed_tablet", content = { FeedUi(feed()) })
}
