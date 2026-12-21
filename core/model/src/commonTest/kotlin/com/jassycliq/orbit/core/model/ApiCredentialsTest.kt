package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class ApiCredentialsTest {
    @Test
    fun redditKeepsTheUnscopedStorage() {
        assertNull(ApiCredentials(source = SourceKind.Reddit, lemmyInstance = "lemmy.world").storageScope)
    }

    @Test
    fun lemmyStorageIsPerInstanceWhateverTheSpelling() {
        val typed = listOf("lemmy.world", "https://Lemmy.World/", " https://lemmy.world/c/pics ")
        typed.forEach { assertEquals("lemmy@lemmy.world", ApiCredentials(source = SourceKind.Lemmy, lemmyInstance = it).storageScope) }
        assertNotEquals(
            ApiCredentials(source = SourceKind.Lemmy, lemmyInstance = "lemmy.world").storageScope,
            ApiCredentials(source = SourceKind.Lemmy, lemmyInstance = "lemmy.ml").storageScope,
        )
        assertEquals("lemmy@", ApiCredentials(source = SourceKind.Lemmy).storageScope)
    }
}
