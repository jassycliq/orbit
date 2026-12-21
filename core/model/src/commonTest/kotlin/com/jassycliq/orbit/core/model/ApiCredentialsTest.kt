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

    @Test
    fun pieFedHasItsOwnInstanceAndStorage() {
        val credentials = ApiCredentials(source = SourceKind.PieFed, lemmyInstance = "lemmy.world", piefedInstance = "https://PieFed.Social/")
        assertEquals("piefed@piefed.social", credentials.storageScope)
        assertEquals("https://piefed.social", credentials.instanceBaseUrl)
        // The same host on another source is other data: ids and accounts differ.
        assertNotEquals(
            ApiCredentials(source = SourceKind.Lemmy, lemmyInstance = "piefed.social").storageScope,
            credentials.storageScope,
        )
        assertEquals("piefed.social", credentials.withInstance(SourceKind.PieFed, "piefed.social").piefedInstance)
        assertEquals("lemmy.world", credentials.withInstance(SourceKind.PieFed, "x").lemmyInstance)
    }

    @Test
    fun redditHasNoInstance() {
        val credentials = ApiCredentials(lemmyInstance = "lemmy.world", piefedInstance = "piefed.social")
        assertNull(credentials.instanceBaseUrl)
        assertEquals(credentials, credentials.withInstance(SourceKind.Reddit, "x"))
    }
}
