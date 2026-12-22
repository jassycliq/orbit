package com.jassycliq.orbit.core.screenshots

import com.jassycliq.orbit.core.model.CommentLink
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.VoteDirection
import kotlin.time.Clock

/**
 * Sample content for the screenshot tests. Timestamps are relative to now because the UI prints ages
 * ("5h"), so a fixed epoch would make the goldens drift day by day. No image URLs: Coil can't load them
 * in Robolectric, and placeholders keep the goldens stable.
 */
object Fixtures {
    private fun hoursAgo(hours: Int): Long = Clock.System.now().epochSeconds - hours * 3600L

    fun post(
        id: String,
        title: String,
        subreddit: String = "androiddev",
        author: String = "compose_fan",
        score: Int = 1234,
        comments: Int = 56,
        hours: Int = 5,
        selfText: String = "",
        flair: String? = null,
        vote: VoteDirection = VoteDirection.None,
        isStickied: Boolean = false,
        isNsfw: Boolean = false,
        domain: String = "self.$subreddit",
    ) = Post(
        id = id,
        title = title,
        author = author,
        subreddit = subreddit,
        score = score,
        commentCount = comments,
        createdUtcSeconds = hoursAgo(hours),
        permalink = "/r/$subreddit/comments/$id/",
        url = "https://www.reddit.com/r/$subreddit/comments/$id/",
        domain = domain,
        selfText = selfText,
        isSelf = selfText.isNotEmpty(),
        isNsfw = isNsfw,
        isSpoiler = false,
        isStickied = isStickied,
        flair = flair,
        vote = vote,
        isSaved = false,
        thumbnailUrl = null,
        media = Media.None,
    )

    val posts = listOf(
        post(
            id = "a1",
            title = "Weekly \"anything goes\" thread",
            author = "AutoModerator",
            score = 12,
            comments = 87,
            hours = 20,
            isStickied = true,
            selfText = "Ask anything about Android development here.",
        ),
        post(
            id = "a2",
            title = "Material 3 Expressive is now stable in Compose. What are you migrating first?",
            score = 2841,
            comments = 312,
            hours = 3,
            flair = "Discussion",
            vote = VoteDirection.Up,
            selfText = "The new motion scheme and shape morphing feel great. Curious what everyone's doing.",
        ),
        post(
            id = "a3",
            title = "I rebuilt my app's media viewer with swipe-to-dismiss and pinch zoom",
            subreddit = "kotlin",
            author = "pixel_pusher",
            score = 967,
            comments = 48,
            hours = 7,
            domain = "github.com",
        ),
        post(
            id = "a4",
            title = "Robolectric screenshots in CI without an emulator",
            score = 431,
            comments = 19,
            hours = 11,
            flair = "Tooling",
            selfText = "Roborazzi + native graphics works surprisingly well.",
        ),
    )

    /** Names as federated sources send them (name@instance), with an upvote ratio: the longest details a row has to fit. */
    val longNamePosts = listOf(
        post("n1", "We must insist on a point payment up front [Hard]", "thesimpsons@lemmy.world", "MimicJar@lemmy.world", score = 16, comments = 6, hours = 9).copy(upvoteRatio = 1f),
        post("n2", "You ever wish Black Widow was a dragon?", "dragons@pawb.social", "miles@pawb.social", score = 11, comments = 0, hours = 6).copy(upvoteRatio = 0.92f),
        post("n3", "Hospital contractor sparks concerns", "a_very_long_community_name@lemmy.dbzer0.com", "someone_with_a_long_name@lemmy.blahaj.zone", score = 24_310, comments = 1_204, hours = 30)
            .copy(upvoteRatio = 0.98f, editedUtcSeconds = hoursAgo(2)),
        post("n4", "Short names stay on one line", "pics", "ana", score = 193, comments = 29, hours = 6).copy(upvoteRatio = 0.98f),
    )

    private fun comment(
        id: String,
        author: String,
        body: String,
        depth: Int = 0,
        score: Int = 42,
        hours: Int = 2,
        isSubmitter: Boolean = false,
        replies: List<CommentNode> = emptyList(),
    ) = CommentNode.Comment(
        id = id,
        depth = depth,
        author = author,
        body = body,
        score = score,
        createdUtcSeconds = hoursAgo(hours),
        isSubmitter = isSubmitter,
        isStickied = false,
        vote = VoteDirection.None,
        isSaved = false,
        flair = null,
        replies = replies,
    )

    val comments: List<CommentNode> = listOf(
        comment(
            id = "c1",
            author = "pixel_pusher",
            body = "Button groups and the **new FAB menu** first. The flexible app bars are a close second.",
            score = 512,
            replies = listOf(
                comment(
                    id = "c2",
                    author = "compose_fan",
                    body = "Same here. The morphing loading indicator is a nice touch too.",
                    depth = 1,
                    score = 128,
                    hours = 1,
                    isSubmitter = true,
                    replies = listOf(
                        comment("c3", "kotlin_coder", "Wait until you try it with predictive back.", depth = 2, score = 33, hours = 1),
                    ),
                ),
                CommentNode.More(id = "m1", depth = 1, parentId = "c1", count = 7, childIds = listOf("x1", "x2")),
            ),
        ),
        comment(
            id = "c4",
            author = "material_nerd",
            body = "Honestly the shapes library. Swapping corner styles per state is so easy now.",
            score = 204,
            hours = 2,
        ),
    )

    val inbox = listOf(
        InboxItem(
            id = "i1", kind = InboxItem.Kind.CommentReply, author = "kotlin_coder", recipient = null,
            subject = "comment reply", body = "Thanks, that fixed my Gradle sync!", subreddit = "androiddev",
            postTitle = "Robolectric screenshots in CI without an emulator", createdUtcSeconds = hoursAgo(1),
            isUnread = true, score = 3, vote = VoteDirection.None,
            target = CommentLink("androiddev", "a4", "c9"), threadId = null,
        ),
        InboxItem(
            id = "i2", kind = InboxItem.Kind.Message, author = "pixel_pusher", recipient = null,
            subject = "Media viewer source?", body = "Hey, is the swipe-to-dismiss code on GitHub anywhere?",
            subreddit = null, postTitle = null, createdUtcSeconds = hoursAgo(4), isUnread = true, score = 0,
            vote = VoteDirection.None, target = null, threadId = "i2",
        ),
        InboxItem(
            id = "i3", kind = InboxItem.Kind.Mention, author = "material_nerd", recipient = null,
            subject = "username mention", body = "u/compose_fan wrote a great post about this last week.",
            subreddit = "Kotlin", postTitle = "Best resources for learning Compose?", createdUtcSeconds = hoursAgo(26),
            isUnread = false, score = 11, vote = VoteDirection.Up,
            target = CommentLink("Kotlin", "b1", "c7"), threadId = null,
        ),
    )

    val subreddits = listOf(
        Subreddit("androiddev", "Android Developers", 1_234_567, null, false, "News for Android developers."),
        Subreddit("Kotlin", "Kotlin", 456_789, null, false, "Discussion about Kotlin."),
        Subreddit("apolloapp", "Apollo", 98_765, null, false, "The Apollo community."),
    )
}
