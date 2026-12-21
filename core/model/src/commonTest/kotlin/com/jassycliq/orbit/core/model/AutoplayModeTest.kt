package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AutoplayModeTest {
    @Test
    fun wifiOnlyFollowsTheNetwork() {
        assertTrue(AutoplayMode.Always.allows(onUnmeteredNetwork = false))
        assertTrue(AutoplayMode.WifiOnly.allows(onUnmeteredNetwork = true))
        assertFalse(AutoplayMode.WifiOnly.allows(onUnmeteredNetwork = false))
        assertFalse(AutoplayMode.Never.allows(onUnmeteredNetwork = true))
    }
}
