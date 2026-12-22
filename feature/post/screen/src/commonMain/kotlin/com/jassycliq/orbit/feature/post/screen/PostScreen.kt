package com.jassycliq.orbit.feature.post.screen

import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.jassycliq.orbit.core.navigation.PaneContent
import com.jassycliq.orbit.core.navigation.PaneDetailScreen

/**
 * A post with its comment thread. With [commentId] it opens Apollo's isolated context view instead: the
 * linked comment, its replies and up to [context] parents, with "Load parent comments" and "View all
 * comments" to widen it (comment permalinks and inbox replies). With [showMedia] false the header leaves out
 * the post's media (the media viewer's comments sheet sits over that media already).
 */
@CommonParcelize
data class PostScreen(
    val postId: String,
    val subreddit: String = "",
    val commentId: String? = null,
    val context: Int = DEFAULT_CONTEXT,
    val showMedia: Boolean = true,
) : PaneDetailScreen, CommonParcelable {
    override val paneContent: PaneContent get() = PaneContent.Post

    companion object {
        /** Parents shown above a linked comment, matching the `?context=3` inbox permalinks. */
        const val DEFAULT_CONTEXT = 3
    }
}
