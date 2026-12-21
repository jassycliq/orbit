package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SourceCapabilitiesTest {
    @Test
    fun contentRefKeysRoundTrip() {
        listOf(ContentRef.Post("abc"), ContentRef.Comment("42"), ContentRef.Message("m1")).forEach {
            assertEquals(it, ContentRef.parse(it.key))
        }
        assertEquals("post:abc", ContentRef.Post("abc").key)
        assertNull(ContentRef.parse("t3_abc"))
        assertNull(ContentRef.parse("post:"))
    }

    @Test
    fun readOnlyDropsEverythingThatNeedsAnAccount() {
        val readOnly = SourceCapabilities.All.without(SourceFeature.NeedsAccount)
        assertFalse(SourceFeature.Vote in readOnly)
        assertFalse(SourceFeature.Inbox in readOnly)
        assertTrue(SourceFeature.Scores in readOnly)
        assertTrue(SourceFeature.Communities in readOnly)
    }

    @Test
    fun profileSectionsFollowTheSource() {
        val noFriends = ProfileSection.entries - ProfileSection.Friends
        assertEquals(
            listOf(ProfileSection.Overview, ProfileSection.Posts, ProfileSection.Comments),
            ProfileSection.visibleFor(isSelf = false, available = noFriends),
        )
        assertFalse(ProfileSection.Friends in ProfileSection.visibleFor(isSelf = true, available = noFriends))
    }
}
