package com.jassycliq.orbit.core.model

/** Apollo's "Upvote on Save": whether saving an item should also upvote it. */
object UpvoteOnSave {
    /**
     * True when [saving] (not unsaving) with the setting [enabled], on a source that [canVote], and the item
     * isn't upvoted already. A downvote flips to an upvote, as a fresh vote would.
     */
    fun applies(saving: Boolean, enabled: Boolean, canVote: Boolean, current: VoteDirection): Boolean =
        saving && enabled && canVote && current != VoteDirection.Up
}
