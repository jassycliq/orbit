package com.jassycliq.orbit.data.permissions

import com.jassycliq.orbit.core.permissions.Permission
import com.jassycliq.orbit.core.permissions.PromptKind
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PromptHostTest {
    @Test
    fun showsThePromptUntilAnswered() = runTest {
        val host = PromptHost()
        val answer = async { host.ask(Permission.SaveToGallery, PromptKind.Rationale) }
        runCurrent()
        val shown = host.prompt.value!!
        assertEquals(Permission.SaveToGallery, shown.permission)
        assertEquals(PromptKind.Rationale, shown.kind)
        shown.answer(true)
        assertTrue(answer.await())
        assertNull(host.prompt.value)
    }

    @Test
    fun backingOutAnswersFalse() = runTest {
        val host = PromptHost()
        val answer = async { host.ask(Permission.InstallPackages, PromptKind.OpenSettings) }
        runCurrent()
        host.prompt.value!!.answer(false)
        assertFalse(answer.await())
    }

    @Test
    fun cancellingTakesThePromptDown() = runTest {
        val host = PromptHost()
        val answer = async { host.ask(Permission.Notifications, PromptKind.Rationale) }
        runCurrent()
        answer.cancel()
        runCurrent()
        assertNull(host.prompt.value)
    }
}
