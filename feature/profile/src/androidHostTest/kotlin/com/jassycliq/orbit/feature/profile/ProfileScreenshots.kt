package com.jassycliq.orbit.feature.profile

import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.UserComment
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.screenshots.Fixtures
import com.jassycliq.orbit.core.screenshots.ROW_WIDTHS_WINDOW
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.widthsSnapshot
import com.jassycliq.orbit.data.settings.AppearanceSettings
import org.junit.Test
import org.robolectric.annotation.Config

class ProfileScreenshots : ScreenshotTest() {
    /** Post and comment rows with name@instance names, from a phone's width down to a split screen's. */
    @Test
    @Config(qualifiers = ROW_WIDTHS_WINDOW)
    fun rowWidths() = widthsSnapshot("profile_row_widths") {
        Fixtures.longNamePosts.take(3).forEach { post ->
            ProfilePostRow(
                item = ProfileItem.PostItem(post.copy(media = Media.Image("https://example.com/${post.id}.jpg", 1200, 900), isSaved = true), isHidden = true),
                appearance = AppearanceSettings(),
                selected = false,
                twoPane = false,
                category = "Read later",
                onEvent = {},
            )
        }
        val post = Fixtures.longNamePosts[0]
        val comment = UserComment(
            id = "c1",
            author = post.author,
            body = "The one with the blood drive.",
            score = 42,
            createdUtcSeconds = post.createdUtcSeconds,
            subreddit = post.subreddit,
            postId = post.id,
            postTitle = post.title,
            permalink = post.permalink,
            vote = VoteDirection.None,
            isSaved = false,
        )
        ProfileCommentRow(ProfileItem.CommentItem(comment), selected = false, twoPane = false, category = null, onEvent = {})
    }
}
