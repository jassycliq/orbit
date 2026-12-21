package com.jassycliq.orbit.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UserFacingStringsTest {
    private fun flagged(source: String) = UserFacingStrings.scan(source).map { it.literal }

    @Test
    fun flagsCopyInUiCode() {
        val source = """
            Text("Save")
            Icon(Icons.Filled.Close, "Remove image")
            snackbar.showSnackbar("Saved!")
            message = "Couldn't load posts."
            Text("with u/${'$'}name")
            Text("${'$'}{count} comments")
        """.trimIndent()
        assertEquals(listOf("Save", "Remove image", "Saved!", "Couldn't load posts.", "with u/x", "x comments"), flagged(source))
    }

    @Test
    fun ignoresKeysPathsAndRedditNames() {
        val source = """
            item(key = "header") {}
            val path = "/r/${'$'}sub/about.json"
            Text("r/${'$'}{post.subreddit}")
            Text("u/${'$'}author")
            setRequestProperty("User-Agent", agent)
            val file = "DASH_AUDIO_128.mp4"
            val host = "v.redd.it"
            val icon = icon("VolumeUp")
            Text("${'$'}{current + 1} / ${'$'}count")
            Text("99+")
            if (hostOf(url) != "www.") Unit
            val age = "${'$'}{s / 60}m"
        """.trimIndent()
        assertEquals(emptyList(), flagged(source))
    }

    @Test
    fun skipsCommentsDeveloperErrorsAndMarkedLines() {
        val source = """
            // Apollo's "Saved!" toast
            /* "Hide read" and "Mark all read" */
            /** Shows "Pick a post". */
            error("LocalWindowAdaptiveInfo is provided by OrbitApp")
            require(ok) { "Not ready to submit" }
            throw IOException("Couldn't write file")
            @Suppress("DEPRECATION")
            val name = "Photo" // not-ui-text: vector name
            // not-ui-text: header
            setRequestProperty("X-Agent", "Orbit app")
            val c = '"'
        """.trimIndent()
        assertEquals(emptyList(), flagged(source))
    }

    @Test
    fun readsRawStringsAndNestedTemplates() {
        val source = "val a = \"${'$'}{map[\"key\"]} items left\"\nval b = \"\"\"Hello there\"\"\""
        assertEquals(listOf("x items left", "Hello there"), flagged(source))
        assertEquals(2, UserFacingStrings.scan(source).last().line)
    }

    @Test
    fun singleWords() {
        assertTrue(UserFacingStrings.looksLikeText("Cancel"))
        assertTrue(UserFacingStrings.looksLikeText("GIF"))
        assertFalse(UserFacingStrings.looksLikeText("popular"))
        assertFalse(UserFacingStrings.looksLikeText("t3_"))
        assertFalse(UserFacingStrings.looksLikeText("•"))
    }
}
