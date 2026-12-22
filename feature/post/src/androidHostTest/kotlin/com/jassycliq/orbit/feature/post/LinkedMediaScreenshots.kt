package com.jassycliq.orbit.feature.post

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.jassycliq.orbit.core.media.LinkedMediaStyle
import com.jassycliq.orbit.core.media.rememberInlineTurns
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentTree
import com.jassycliq.orbit.core.screenshots.Devices
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.PlainPictures
import com.jassycliq.orbit.core.screenshots.ROW_WIDTHS_WINDOW
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import com.jassycliq.orbit.core.screenshots.widthsSnapshot
import org.junit.Rule
import org.junit.Test
import org.robolectric.annotation.Config

/** Comments show the images and videos they link to: whole, in a fixed amount of room, and beside their text. */
class LinkedMediaScreenshots : ScreenshotTest() {
    @get:Rule
    val pictures = PlainPictures(width = 160, height = 120) { Color(0xFF4C6E91) }

    @Test
    fun comments() = snapshot("post_comment_media", content = { Comments() })

    @Test
    fun commentsDark() = snapshot("post_comment_media_dark", dark = true, content = { Comments() })

    @Test
    @Config(qualifiers = Devices.TABLET)
    fun commentsTablet() = snapshot("post_comment_media_tablet", content = { Comments() })

    /** The row sizes itself to its content first, so media in a narrow pane mustn't leave it too tall. */
    @Test
    @Config(qualifiers = ROW_WIDTHS_WINDOW)
    fun commentWidths() = widthsSnapshot("post_comment_media_widths", rows = { Comments() })

    @Composable
    private fun Comments() {
        val style = LinkedMediaStyle(blurred = false, autoplay = false, showProgress = false, turns = rememberInlineTurns())
        val rows = CommentTree.flatten(thread, emptySet())
        Column(content = { rows.forEach { row -> CommentItem(row, row.node as CommentNode.Comment, onEvent = {}, onLongPress = {}, mediaStyle = style) } })
    }

    private val thread = listOf(
        comment(
            "a", 0, "![](https://lemmy.world/pictrs/image/one.webp)",
            comment("b", 1, "This is [the clip](https://example.com/clip.mp4) they meant.", comment("c", 2, "No picture here, just r/pics.")),
        ),
    )

    private fun comment(id: String, depth: Int, body: String, vararg replies: CommentNode) =
        (Fixtures.comments.first() as CommentNode.Comment).copy(id = id, depth = depth, body = body, replies = replies.toList())
}
