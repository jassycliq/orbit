package com.jassycliq.orbit.feature.post

import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommentTree
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import org.junit.Test

class PostScreenshots : ScreenshotTest() {
    private fun post(collapsed: Set<String> = emptySet()) = PostState(
        post = Fixtures.posts[1],
        rows = CommentTree.flatten(Fixtures.comments, collapsed),
        sort = CommentSort.Confidence,
        isLoading = false,
        isRefreshing = false,
        loadingMoreIds = emptySet(),
        error = null,
        message = null,
        username = "compose_fan",
        externalUrl = null,
        isContextView = false,
        hasMoreParents = false,
        isLoadingParents = false,
        focusedIndex = null,
        allCollapsed = false,
        newCount = 0,
        commentSettings = CommentSettings(),
        savedPrompt = null,
        categoryPicker = null,
        categories = emptyList(),
        categoryOf = emptyMap(),
        appearance = AppearanceSettings(),
        eventSink = {},
    )

    @Test
    fun comments() = snapshot("post_comments", content = { PostUi(post()) })

    @Test
    fun commentsDark() = snapshot("post_comments_dark", dark = true, content = { PostUi(post()) })

    @Test
    fun collapsedThread() = snapshot("post_comments_collapsed", content = { PostUi(post(collapsed = setOf("c1"))) })
}
