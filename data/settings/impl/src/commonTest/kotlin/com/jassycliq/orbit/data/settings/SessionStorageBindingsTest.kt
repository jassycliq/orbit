package com.jassycliq.orbit.data.settings

import kotlin.test.Test
import kotlin.test.assertEquals

class SessionStorageBindingsTest {
    @Test
    fun eachLemmyInstanceGetsASafeFileOfItsOwn() {
        assertEquals("source-lemmy@lemmy.world.preferences_pb", SessionStorageBindings.sessionFileName("lemmy@lemmy.world"))
        assertEquals("source-lemmy@host_8536.preferences_pb", SessionStorageBindings.sessionFileName("lemmy@host:8536"))
        assertEquals("source-lemmy@.._.._x.preferences_pb", SessionStorageBindings.sessionFileName("lemmy@../../x"))
    }
}
