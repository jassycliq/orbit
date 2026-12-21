package com.jassycliq.orbit.feature.post

import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommentTree
import com.jassycliq.orbit.core.model.CommentsTheme
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.LARGEST_FONT_SCALE
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.screenSnapshot
import com.jassycliq.orbit.core.screenshots.snapshot
import com.jassycliq.orbit.core.designsystem.components.ShareAsImageSheet
import com.jassycliq.orbit.core.designsystem.components.ShareCommentCard
import com.jassycliq.orbit.core.designsystem.components.ShareImageParts
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import org.junit.Test
import org.robolectric.annotation.Config
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.CommentFind
import com.jassycliq.orbit.core.screenshots.Devices

class PostScreenshots : ScreenshotTest() {
    private fun post(collapsed: Set<String> = emptySet(), find: CommentFind? = null) = PostState(
        post = Fixtures.posts[1],
        rows = CommentTree.flatten(Fixtures.comments, collapsed),
        find = find,
        findIndex = find?.currentId?.let { id -> CommentTree.flatten(Fixtures.comments, collapsed).indexOfFirst { it.node.id == id } },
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

    /** The second rail set (Settings › Comments theme › Ocean). */
    @Test
    fun commentsOcean() = snapshot("post_comments_ocean", commentsTheme = CommentsTheme.Ocean, content = { PostUi(post()) })

    @Test
    fun commentsOceanDark() = snapshot("post_comments_ocean_dark", dark = true, commentsTheme = CommentsTheme.Ocean, content = { PostUi(post()) })

    /** 200% font size: the header links, comment metadata and bodies wrap instead of clipping. */
    @Test
    fun commentsLargestFont() = snapshot("post_comments_font_200", fontScale = LARGEST_FONT_SCALE, content = { PostUi(post()) })

    /** Find in Comments: the bar above the keyboard with its n/m count, matches tinted, the selected one strongest. */
    @Test
    fun findInComments() = snapshot("post_find_in_comments", content = { PostUi(post(find = CommentFind().search(Fixtures.comments, "the").next())) })

    @Test
    fun findInCommentsDark() = snapshot("post_find_in_comments_dark", dark = true, content = { PostUi(post(find = CommentFind().search(Fixtures.comments, "zzz"))) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun findInCommentsTablet() = snapshot("post_find_in_comments_tablet", content = { PostUi(post(find = CommentFind().search(Fixtures.comments, "the"))) })

    /** The Live sort's "N new comments" pill, shown while you're scrolled away from the top. */
    @Test
    fun liveNewPill() = snapshot("post_live_new_pill", content = { Box(Modifier.padding(Dimens.space16), content = { LiveNewPill(count = 3, onClick = {}) }) })

    /** Share as Image of a reply with its parent and one level of replies, the post and reply-level stepper offered. */
    @Test
    fun shareCommentImage() = screenSnapshot("post_share_comment_image") {
        ShareAsImageSheet(
            onDismiss = {},
            onCopied = {},
            onFailed = {},
            offerParts = ShareImageParts(post = true, parents = true, replyDepth = 1),
            card = { ShareCommentCard(CommentTree.shareThread(Fixtures.comments, "c2", parents = true, replyDepth = 1), focusedId = "c2", post = null) },
        )
    }
}
