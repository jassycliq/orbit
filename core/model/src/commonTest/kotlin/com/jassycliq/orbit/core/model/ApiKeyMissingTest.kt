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
}
