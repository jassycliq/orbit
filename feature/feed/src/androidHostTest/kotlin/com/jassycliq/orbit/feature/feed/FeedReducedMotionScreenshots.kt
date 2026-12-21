package com.jassycliq.orbit.feature.feed

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.NoMotion
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshotFramesAfter
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.FeedSettings
import com.jassycliq.orbit.data.settings.PostLayout
import org.junit.Rule
import org.junit.Test

/**
 * The feed with "Remove animations" on (design/MOTION_AUDIT.md M25): things that normally scale or fade in
 * must be fully there two frames after they're asked for.
 */
class FeedReducedMotionScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule(ComposeUiTestConfig(effectContext = NoMotion))

    /** The Hide Read button normally grows out of its corner; with animations off it's simply there. */
    @Test
    fun hideReadButtonAppearsAtOnce() {
        val read = mutableStateOf(false)
        compose.snapshotFramesAfter("feed_reduced_motion_hide_read", read, content = { FeedUi(feed(hasReadPosts = read.value)) })
        compose.onNodeWithContentDescription("Hide read").assertIsDisplayed()
    }

    /** Loading normally fades into the list; with animations off the list replaces it at once. */
    @Test
    fun loadedFeedReplacesSpinnerAtOnce() {
        val loaded = mutableStateOf(false)
        compose.snapshotFramesAfter("feed_reduced_motion_loaded", loaded, content = { FeedUi(feed(isLoading = !loaded.value)) })
        compose.onNodeWithText(Fixtures.posts.first().title).assertIsDisplayed()
    }

    private fun feed(hasReadPosts: Boolean = true, isLoading: Boolean = false) = FeedState(
        title = "Home",
        sort = FeedSort.Best,
        timeRange = null,
        posts = Fixtures.posts,
        isLoading = isLoading,
        isRefreshing = false,
        isAppending = false,
        endReached = false,
        error = null,
        appearance = AppearanceSettings(postLayout = PostLayout.Large),
        layout = PostLayout.Large,
        feedSettings = FeedSettings(showHideReadButton = true),
        readIds = if (hasReadPosts) setOf("a4") else emptySet(),
        hasReadPosts = hasReadPosts,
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
}
