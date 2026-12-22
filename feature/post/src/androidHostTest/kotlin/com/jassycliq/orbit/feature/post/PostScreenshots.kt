package com.jassycliq.orbit.feature.post

import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommentTree
import com.jassycliq.orbit.core.model.CommentsTheme
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.LARGEST_FONT_SCALE
import com.jassycliq.orbit.core.screenshots.ROW_WIDTHS_WINDOW
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.screenSnapshot
import com.jassycliq.orbit.core.screenshots.snapshot
import com.jassycliq.orbit.core.screenshots.widthsSnapshot
import com.jassycliq.orbit.core.designsystem.components.ShareAsImageSheet
import com.jassycliq.orbit.core.designsystem.components.ShareCommentCard
import com.jassycliq.orbit.core.designsystem.components.ShareImageParts
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import org.junit.Test
import org.robolectric.annotation.Config
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.model.CommentFind
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.screenshots.Devices

class PostScreenshots : ScreenshotTest() {
    private fun post(collapsed: Set<String> = emptySet(), find: CommentFind? = null, edited: Boolean = false) = PostState(
        post = if (edited) Fixtures.posts[1].copy(upvoteRatio = 0.94f, editedUtcSeconds = Fixtures.posts[1].createdUtcSeconds + 600) else Fixtures.posts[1],
        rows = CommentTree.flatten(if (edited) editedComments() else Fixtures.comments, collapsed),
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

    /** The first comment, edited: its header shows the edited pencil. */
    private fun editedComments() = Fixtures.comments.mapIndexed { index, node ->
        if (index == 0 && node is CommentNode.Comment) node.copy(editedUtcSeconds = node.createdUtcSeconds + 300) else node
    }

    @Test
    fun comments() = snapshot("post_comments", content = { PostUi(post()) })

    /** Apollo's edited pencil and % upvoted on the post page header and an edited comment. */
    @Test
    fun editedAndRatio() = snapshot("post_edited_ratio", content = { PostUi(post(edited = true)) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun editedAndRatioTablet() = snapshot("post_edited_ratio_tablet", content = { PostUi(post(edited = true)) })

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

    /** The post's header and comments with name@instance names, from a phone's width down to a split screen's. */
    @Test
    @Config(qualifiers = ROW_WIDTHS_WINDOW)
    fun longNameWidths() = widthsSnapshot("post_long_name_widths") {
        val mediaStyle = rememberLinkedMediaStyle(Fixtures.longNamePosts[0], AppearanceSettings())
        PostHeader(Fixtures.longNamePosts[0], isMine = false, allCollapsed = false, appearance = AppearanceSettings(), mediaStyle = mediaStyle, onEvent = {}, onRequestDelete = {})
        CommentTree.flatten(Fixtures.comments, setOf("c2")).forEach { row ->
            val comment = row.node as? CommentNode.Comment ?: return@forEach
            CommentItem(row, comment.copy(author = "${comment.author}@lemmy.world", isSaved = comment.depth == 0, editedUtcSeconds = comment.createdUtcSeconds + 60), onEvent = {}, onLongPress = {}, mediaStyle = mediaStyle)
        }
    }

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
    fun liveNewPill() = snapshot("post_live_new_pill", content = { Box(Modifier.padding(Dimens.space16), content = { NewCommentsPill(count = 3, onClick = {}, icon = Icons.Filled.KeyboardArrowUp) }) })

    /** Opened from its row, and the comments didn't load. (Loading ones aren't captured: their endless animation never lets Robolectric go idle.) */
    @Test
    fun commentsFailed() = snapshot("post_comments_failed", content = { PostUi(post().copy(rows = emptyList(), error = "Couldn't load comments.")) })

    /** A thread from the cache whose refresh found newer comments. */
    @Test
    fun newCommentsWaiting() = snapshot("post_new_comments_waiting", content = { PostUi(post().copy(waitingCount = 3)) })

    @Test
    @Config(qualifiers = Devices.FOLDABLE)
    fun newCommentsWaitingFoldable() = snapshot("post_new_comments_waiting_foldable", content = { PostUi(post().copy(waitingCount = 3)) })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun newCommentsWaitingTablet() = snapshot("post_new_comments_waiting_tablet", content = { PostUi(post().copy(waitingCount = 3)) })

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
