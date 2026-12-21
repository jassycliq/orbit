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

    /** Reply to a post (`t3_`) or comment (`t1_`). [context] is shown above the editor. */
    @CommonParcelize
    data class Reply(val parentFullname: String, val parentAuthor: String, val context: String) : Mode

    /** Edit your own comment or self post. */
    @CommonParcelize
    data class Edit(val fullname: String, val original: String) : Mode

    /** Submit a post; [subreddit] may be blank (picked in the composer). */
    @CommonParcelize
    data class NewPost(val subreddit: String) : Mode

    /**
     * Crosspost [postFullname] (a `t3_`) to a subreddit picked in the composer. The title starts as the
     * original's; [isNsfw] carries over so a NSFW post isn't crossposted unmarked.
     */
    @CommonParcelize
    data class Crosspost(
        val postFullname: String,
        val title: String,
        val subreddit: String,
        val author: String,
        val isNsfw: Boolean,
    ) : Mode

    sealed interface Result : PopResult, CommonParcelable

    @CommonParcelize
    data class Replied(
        val parentFullname: String,
        val commentId: String,
        val author: String,
        val body: String,
        val createdUtcSeconds: Long,
    ) : Result

    @CommonParcelize
    data class Edited(val fullname: String, val body: String) : Result

    @CommonParcelize
    data class Submitted(val postId: String, val subreddit: String) : Result
}
