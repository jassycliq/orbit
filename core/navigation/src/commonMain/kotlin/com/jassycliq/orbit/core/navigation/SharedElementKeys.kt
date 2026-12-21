package com.jassycliq.orbit.core.navigation

/*
 * Shared element keys. A key names one object that appears on two screens (the same image, the same
 * title), so both sides must build it from the same data. They live here, beside the screens, so a feature
 * and the feature it opens can match keys without depending on each other.
 */

/**
 * A post's media: feed and profile thumbnails, the post page's header media and the media viewer.
 * [blurred] media (NSFW/spoiler previews) only matches other blurred media, so a blurred thumbnail never
 * morphs into the revealed image in the viewer; that one crossfades instead.
 */
data class PostMediaKey(val postId: String, val blurred: Boolean = false)

/** A post's title: feed row to post page (shared bounds, so the text scales rather than reflows). */
data class PostTitleKey(val postId: String)

/** A subreddit's name: the r/ link or search result you tapped and the title of that subreddit's feed. */
data class SubredditNameKey private constructor(val name: String) {
    companion object {
        /** Reddit names are case-insensitive, and links don't always match the subreddit's own casing. */
        operator fun invoke(name: String): SubredditNameKey = SubredditNameKey(name.lowercase())
    }
}

/** A subreddit's icon: a search result and the subreddit header. */
data class SubredditIconKey(val name: String)

/** A user's name: the u/ link you tapped and the name in that profile's header. */
data class UserNameKey private constructor(val username: String) {
    companion object {
        operator fun invoke(username: String): UserNameKey = UserNameKey(username.lowercase())
    }
}

/** An inbox conversation: its row in the inbox and the message thread it opens. */
data class MessageThreadKey(val id: String)

/** A message thread's subject: its inbox row and the thread's header. */
data class MessageSubjectKey(val id: String)
