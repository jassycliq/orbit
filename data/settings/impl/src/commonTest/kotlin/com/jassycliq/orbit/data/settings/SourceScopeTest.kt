package com.jassycliq.orbit.data.settings

import androidx.datastore.preferences.core.mutablePreferencesOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class SourceScopeTest {
    @Test
    fun redditKeepsTheOriginalKeyNames() {
        assertEquals("read_post_ids", SourceScope.string("read_post_ids", mutablePreferencesOf()).name)
        val reddit = mutablePreferencesOf(SourceScope.DATA_SOURCE to "Reddit", SourceScope.LEMMY_INSTANCE to "lemmy.world")
        assertEquals("saved_categories", SourceScope.stringSet("saved_categories", reddit).name)
    }

    @Test
    fun eachLemmyInstanceGetsItsOwnKeys() {
        val world = mutablePreferencesOf(SourceScope.DATA_SOURCE to "Lemmy", SourceScope.LEMMY_INSTANCE to "https://lemmy.world/")
        val ml = mutablePreferencesOf(SourceScope.DATA_SOURCE to "Lemmy", SourceScope.LEMMY_INSTANCE to "lemmy.ml")
        assertEquals("read_post_ids@lemmy@lemmy.world", SourceScope.string("read_post_ids", world).name)
        assertNotEquals(SourceScope.string("read_post_ids", world), SourceScope.string("read_post_ids", ml))
        assertNotEquals(SourceScope.string("read_post_ids", world), SourceScope.string("read_post_ids", mutablePreferencesOf()))
    }
}
