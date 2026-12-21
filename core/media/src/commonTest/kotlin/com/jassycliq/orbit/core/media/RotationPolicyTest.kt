package com.jassycliq.orbit.core.media

import kotlin.test.Test
import kotlin.test.assertEquals

class RotationPolicyTest {
    @Test
    fun phonesLockToPortraitUnlessTheViewerAsks() {
        assertEquals(RotationPolicy.Portrait, rotationPolicy(enabled = true, isPhone = true, rotationRequested = false))
        assertEquals(RotationPolicy.Sensor, rotationPolicy(enabled = true, isPhone = true, rotationRequested = true))
    }

    @Test
    fun offOrOnTabletsTheSystemDecides() {
        assertEquals(RotationPolicy.System, rotationPolicy(enabled = false, isPhone = true, rotationRequested = false))
        assertEquals(RotationPolicy.System, rotationPolicy(enabled = true, isPhone = false, rotationRequested = false))
        assertEquals(RotationPolicy.System, rotationPolicy(enabled = true, isPhone = false, rotationRequested = true))
    }
}
