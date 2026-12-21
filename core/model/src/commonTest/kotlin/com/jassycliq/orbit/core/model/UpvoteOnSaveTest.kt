package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UpvoteOnSaveTest {
    @Test
    fun savingWithTheSettingOnUpvotes() {
        assertTrue(UpvoteOnSave.applies(saving = true, enabled = true, canVote = true, current = VoteDirection.None))
        assertTrue(UpvoteOnSave.applies(saving = true, enabled = true, canVote = true, current = VoteDirection.Down))
    }

    @Test
    fun nothingWhenOffUnsavingAlreadyUpvotedOrNoVoting() {
        assertFalse(UpvoteOnSave.applies(saving = true, enabled = false, canVote = true, current = VoteDirection.None))
        assertFalse(UpvoteOnSave.applies(saving = false, enabled = true, canVote = true, current = VoteDirection.None))
        assertFalse(UpvoteOnSave.applies(saving = true, enabled = true, canVote = true, current = VoteDirection.Up))
        assertFalse(UpvoteOnSave.applies(saving = true, enabled = true, canVote = false, current = VoteDirection.None))
    }
}
