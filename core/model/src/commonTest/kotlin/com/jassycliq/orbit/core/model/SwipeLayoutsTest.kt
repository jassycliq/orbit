package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SwipeLayoutsTest {
    @Test
    fun defaultsMatchApollo() {
        val layouts = SwipeLayouts.Default
        assertEquals(SwipeSlots(SwipeCommand.Upvote, SwipeCommand.Downvote, SwipeCommand.Reply, SwipeCommand.Save), layouts[SwipeList.Posts])
        assertEquals(SwipeCommand.Collapse, layouts[SwipeList.Comments].trailingShort)
        assertEquals(SwipeCommand.MarkRead, layouts[SwipeList.Inbox].trailingShort)
        assertEquals(SwipeCommand.Save, layouts[SwipeList.ProfileComments].trailingShort)
        SwipeList.entries.forEach { list -> SwipeSlot.entries.forEach { assertTrue(list.defaults[it] in list.options) } }
    }

    @Test
    fun changingASlotOnlyTouchesThatList() {
        val changed = SwipeLayouts.Default.with(SwipeList.Posts, SwipeSlot.TrailingShort, SwipeCommand.Hide)
        assertEquals(SwipeCommand.Hide, changed[SwipeList.Posts].trailingShort)
        assertEquals(SwipeList.Comments.defaults, changed[SwipeList.Comments])
        assertEquals(false, changed.isDefault)
    }

    @Test
    fun settingTheDefaultBackForgetsTheList() {
        val changed = SwipeLayouts.Default
            .with(SwipeList.Inbox, SwipeSlot.LeadingLong, SwipeCommand.None)
            .with(SwipeList.Inbox, SwipeSlot.LeadingLong, SwipeCommand.Downvote)
        assertTrue(changed.isDefault)
    }

    @Test
    fun commandsAListDoesNotOfferAreIgnored() {
        val layouts = SwipeLayouts.Default.with(SwipeList.Inbox, SwipeSlot.LeadingShort, SwipeCommand.Hide)
        assertEquals(SwipeLayouts.Default, layouts)
    }

    @Test
    fun roundTripsThroughStorage() {
        val layouts = SwipeLayouts.Default
            .with(SwipeList.Comments, SwipeSlot.TrailingShort, SwipeCommand.Save)
            .with(SwipeList.Posts, SwipeSlot.LeadingLong, SwipeCommand.None)
        assertEquals(layouts, SwipeLayouts.decode(layouts.encode()))
    }

    @Test
    fun badStoredValuesFallBackToDefaults() {
        assertNull(SwipeSlots.decode("Upvote,Downvote"))
        assertNull(SwipeSlots.decode("Upvote,Downvote,Reply,Teleport"))
        val decoded = SwipeLayouts.decode(
            mapOf(
                SwipeList.Inbox to "Hide,Downvote,MarkRead,Reply",
                SwipeList.Posts to null,
                SwipeList.Comments to "nonsense",
            ),
        )
        assertTrue(decoded.isDefault)
    }
}
