package com.jassycliq.orbit.screenshots

import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommentTree
import com.jassycliq.orbit.feature.post.PostState
import com.jassycliq.orbit.feature.post.PostUi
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
        eventSink = {},
    )

    @Test
    fun comments() = snapshot("post_comments") { PostUi(post()) }

    @Test
    fun commentsDark() = snapshot("post_comments_dark", dark = true) { PostUi(post()) }

    @Test
    fun collapsedThread() = snapshot("post_comments_collapsed") { PostUi(post(collapsed = setOf("c1"))) }
}
