package com.jassycliq.orbit.checks.strings

import com.jassycliq.orbit.checks.CheckHarness
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HardCodedUiTextTest {
    @Test
    fun `flags copy in UI code`() {
        val result = compile(
            """
            fun screen(name: String, count: Int) {
                Text("Save")
                Icon("close", "Remove image")
                showSnackbar("Saved!")
                var message = "Couldn't load posts."
                Text("with u/${'$'}name")
                Text("${'$'}{count} comments")
                Text(""${'"'}Hello there""${'"'})
            }
            """,
        )
        assertEquals(listOf(2, 3, 4, 5, 6, 7, 8), result.errorLines, result.messages)
        assertTrue("\"x comments\"" in result.messages, result.messages)
    }

    @Test
    fun `keys, paths and Reddit names pass`() {
        val result = compile(
            """
            fun screen(sub: String, author: String, current: Int, count: Int, s: Int, url: String) {
                item(key = "header")
                val path = "/r/${'$'}sub/about.json"
                Text("r/${'$'}{sub}")
                Text("u/${'$'}author")
                header("User-Agent", url)
                val file = "DASH_AUDIO_128.mp4"
                val host = "v.redd.it"
                Icon("VolumeUp", null)
                Text("${'$'}{current + 1} / ${'$'}count")
                Text("99+")
                if (url != "www.") Unit
                val age = "${'$'}{s / 60}m"
                Text("popular")
                Text("•")
            }
            """,
        )
        assertEquals(emptyList(), result.errorLines, result.messages)
    }

    @Test
    fun `developer text, annotations, constants and marked lines pass`() {
        val result = compile(
            """
            const val LABEL = "Some label"
            class Failure(message: String) : Exception(message)
            @Suppress("Not a real warning")
            fun screen(ok: Boolean) {
                // Apollo's "Saved!" toast
                /* "Hide read" and "Mark all read" */
                require(ok) { "Not ready to submit" }
                check(ok) { "Not ready to submit" }
                if (!ok) error("LocalWindowAdaptiveInfo is provided by OrbitApp")
                if (!ok) throw IllegalStateException("Couldn't write file")
                if (!ok) throw Failure("Couldn't write ${'$'}ok file")
                println("Loaded the feed")
                Log.e("Orbit", "Coroutine failed")
                testTag("Feed list")
                val name = "Photo" // not-ui-text: vector name
                // not-ui-text: header
                header("X-Agent", "Orbit app")
            }
            """,
        )
        assertEquals(emptyList(), result.errorLines, result.messages)
    }

    @Test
    fun `tests are not checked and the rule can be suppressed`() {
        val code = """
            fun screen() {
                Text("Save")
                @Suppress("ORBIT_HARD_CODED_UI_TEXT")
                val label = "Cancel"
            }
            """
        assertEquals(emptyList(), compile(code, tests = true).errorLines)
        assertEquals(listOf(2), compile(code).errorLines)
        assertEquals(emptyList(), compile(code, disable = listOf("ui-strings")).errorLines)
    }

    @Test
    fun `single words`() {
        assertTrue(UiTextHeuristic.looksLikeText("Cancel"))
        assertTrue(UiTextHeuristic.looksLikeText("GIF"))
        assertFalse(UiTextHeuristic.looksLikeText("popular"))
        assertFalse(UiTextHeuristic.looksLikeText("t3_"))
        assertFalse(UiTextHeuristic.looksLikeText("•"))
    }

    private fun compile(code: String, tests: Boolean = false, disable: List<String> = emptyList()) =
        CheckHarness.compile(code, header = HEADER, tests = tests, disable = disable)

    private companion object {
        val HEADER = """
            package test
            fun Text(text: String) {}
            fun Icon(name: String, contentDescription: String?) {}
            fun showSnackbar(message: String) {}
            fun item(key: String) {}
            fun header(name: String, value: String) {}
            fun testTag(tag: String) {}
            object Log { fun e(tag: String, message: String) {} }
        """
    }
}
