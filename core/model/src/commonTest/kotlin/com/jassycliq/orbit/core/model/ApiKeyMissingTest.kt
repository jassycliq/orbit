package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ApiKeyMissingTest {
    @Test
    fun namesTheServiceOnlyForMissingKeyFailures() {
        assertEquals("Lemmy", ApiKeyMissingException("Lemmy", "no key").missingApiKeyService())
        assertNull(IllegalStateException("boom").missingApiKeyService())
    }

    @Test
    fun carriesWhatTheSourceNeeds() {
        assertEquals(SourceRequirement.ClientId, ApiKeyMissingException("Reddit", "no key").missingSourceRequirement())
        assertEquals(
            SourceRequirement.InstanceUrl,
            ApiKeyMissingException("Lemmy", "no server", SourceRequirement.InstanceUrl).missingSourceRequirement(),
        )
        assertNull(IllegalStateException("boom").missingSourceRequirement())
    }

    @Test
    fun normalizesLemmyInstances() {
        assertEquals("https://lemmy.world", ApiCredentials.normalizeInstance("lemmy.world"))
        assertEquals("https://lemmy.world", ApiCredentials.normalizeInstance(" https://Lemmy.World/c/technology "))
        assertEquals("http://localhost:8536", ApiCredentials.normalizeInstance("http://localhost:8536/"))
        assertNull(ApiCredentials.normalizeInstance("  "))
        assertNull(ApiCredentials(lemmyInstance = "").lemmyBaseUrl)
    }
}
