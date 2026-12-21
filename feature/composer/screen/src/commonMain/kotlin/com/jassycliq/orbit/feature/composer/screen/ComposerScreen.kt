package com.jassycliq.orbit.feature.composer.screen

import com.jassycliq.orbit.core.navigation.CommonParcelable
import com.jassycliq.orbit.core.navigation.CommonParcelize
import com.jassycliq.orbit.core.navigation.FullWindowScreen
import com.slack.circuit.runtime.screen.PopResult
import com.slack.circuit.runtime.screen.Screen

/**
 * The markdown composer: replies, edits, new posts and crossposts. It submits on its own and pops with a [Result],
 * so open it with `rememberAnsweringNavigator<ComposerScreen.Result>` to update the screen underneath.
 */
@CommonParcelize
data class ComposerScreen(val mode: Mode) : Screen, CommonParcelable, FullWindowScreen {

    sealed interface Mode : CommonParcelable

    /** Reply to a post or comment; [parentKey] is its `ContentRef.key`. [context] is shown above the editor. */
    @CommonParcelize
    data class Reply(val parentKey: String, val parentAuthor: String, val context: String) : Mode

    /** Edit your own comment or text post; [key] is its `ContentRef.key`. */
    @CommonParcelize
    data class Edit(val key: String, val original: String) : Mode

    /** Submit a post; [subreddit] may be blank (picked in the composer). */
    @CommonParcelize
    data class NewPost(val subreddit: String) : Mode

    /**
     * Crosspost the post [postId] to a community picked in the composer. The title starts as the
     * original's; [isNsfw] carries over so a NSFW post isn't crossposted unmarked.
     */
    @CommonParcelize
    data class Crosspost(
        val postId: String,
        val title: String,
        val subreddit: String,
        val author: String,
        val isNsfw: Boolean,
    ) : Mode

    sealed interface Result : PopResult, CommonParcelable

    @CommonParcelize
    data class Replied(
        /** The `ContentRef.key` of what was replied to. */
        val parentKey: String,
        val commentId: String,
        val author: String,
        val body: String,
        val createdUtcSeconds: Long,
    ) : Result

    @CommonParcelize
    data class Edited(val key: String, val body: String) : Result

    @CommonParcelize
    data class Submitted(val postId: String, val subreddit: String) : Result
}
