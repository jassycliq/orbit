package com.jassycliq.orbit.feature.link

import com.jassycliq.orbit.core.model.LinkTarget
import com.jassycliq.orbit.core.navigation.DeepLinkResolver
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.feature.feed.screen.FeedScreen
import com.jassycliq.orbit.feature.link.screen.LinkScreen
import com.jassycliq.orbit.feature.media.screen.mediaViewerScreenFor
import com.jassycliq.orbit.feature.post.screen.PostScreen
import com.jassycliq.orbit.feature.profile.screen.ProfileScreen
import com.slack.circuit.runtime.screen.Screen
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject

/**
 * The screen a routed link opens in Orbit, or null when it belongs in the browser. Deep links use this to
 * pick the root of their task: a post link roots at that post, a share link at [LinkScreen] until it resolves.
 */
fun screenFor(target: LinkTarget): Screen? = when (target) {
    is LinkTarget.Post -> PostScreen(
        postId = target.postId,
        commentId = target.commentId,
        context = target.context ?: PostScreen.DEFAULT_CONTEXT,
    )
    is LinkTarget.Subreddit -> FeedScreen(target.name)
    is LinkTarget.User -> ProfileScreen(target.name)
    // Images, Imgur, Giphy, RedGIFs and Streamable open in the viewer (lookups happen inside it).
    is LinkTarget.Image -> mediaViewerScreenFor(target.url)
    is LinkTarget.Video -> mediaViewerScreenFor(target.url)
    is LinkTarget.Hosted -> mediaViewerScreenFor(target.url)
    is LinkTarget.ShareLink -> LinkScreen(target.url)
    is LinkTarget.External -> null
}

/**
 * Deep links for the app graph, so the entry point needs no dependency on this module. The active source
 * reads the link: on Lemmy a Reddit link has no in-app screen and goes to the browser.
 */
@Inject
@ContributesBinding(AppScope::class)
internal class LinkDeepLinkResolver(private val source: ContentRepository) : DeepLinkResolver {
    override fun screenFor(url: String): Screen? = screenFor(source.route(url))
}
