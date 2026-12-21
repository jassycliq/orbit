package com.jassycliq.orbit.data.reddit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class SubmitJsonTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesFlairTemplates() {
        val flairs = SubmitJson.flairTemplates(json.parseToJsonElement(FLAIRS))
        assertEquals(listOf("OC", "Question"), flairs.map { it.text })
        assertTrue(flairs[0].isEditable)
        assertEquals("#ff4500", flairs[0].backgroundColor)
        assertFalse(flairs[0].darkText)
        assertEquals(null, flairs[1].backgroundColor)
        assertTrue(flairs[1].darkText)
    }

    @Test
    fun parsesPostRequirementsAndUsers() {
        assertTrue(SubmitJson.isFlairRequired(json.parseToJsonElement("""{"is_flair_required": true, "title_regexes": []}""")))
        assertFalse(SubmitJson.isFlairRequired(json.parseToJsonElement("{}")))
        val users = SubmitJson.userNames(
            json.parseToJsonElement("""{"kind":"Listing","data":{"children":[{"kind":"t2","data":{"name":"spez"}},{"kind":"t5","data":{"name":"x"}}]}}"""),
        )
        assertEquals(listOf("spez"), users)
    }

    private companion object {
        val FLAIRS = """
            [
              {"id": "a1", "text": "OC", "text_editable": true, "background_color": "#ff4500", "text_color": "light", "type": "text"},
              {"id": "b2", "text": "", "text_editable": false, "background_color": "", "text_color": "dark", "type": "richtext",
               "richtext": [{"e": "emoji", "a": ":q:"}, {"e": "text", "t": " Question"}]}
            ]
        """.trimIndent()
    }
}
