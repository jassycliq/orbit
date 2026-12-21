package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UnmuteVideosTest {
    @Test
    fun neverAndAlwaysIgnoreTheLastChoice() {
        assertTrue(UnmuteVideos.Never.startsMuted(lastViewerMuted = false))
        assertFalse(UnmuteVideos.Always.startsMuted(lastViewerMuted = true))
    }

    @Test
    fun rememberReusesTheLastChoice() {
        assertTrue(UnmuteVideos.Remember.startsMuted(lastViewerMuted = true))
        assertFalse(UnmuteVideos.Remember.startsMuted(lastViewerMuted = false))
    }
}
