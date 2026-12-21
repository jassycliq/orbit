package com.jassycliq.orbit.data.lemmy

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class LemmyCommunityJsonTest {
    private val mapper = LemmyJson("https://lemmy.world")

    private val response = Json.parseToJsonElement(
        """
        {"community_view":{"community":{"id":3,"name":"kotlin","title":"Kotlin","actor_id":"https://lemmy.ml/c/kotlin",
            "description":"Rules: be kind","banner":"https://lemmy.ml/pictrs/b.png","published":"2023-06-01T00:00:00Z"},
          "subscribed":"Pending","counts":{"subscribers":900,"users_active_day":12}},
         "moderators":[{"moderator":{"name":"alice","actor_id":"https://lemmy.world/u/alice"}},
                       {"moderator":{"name":"bob","actor_id":"https://lemmy.ml/u/bob"}}]}
        """.trimIndent(),
    ).jsonObject

    @Test
    fun parsesCommunityInfo() {
        val info = mapper.communityInfo(response)
        assertEquals("kotlin@lemmy.ml", info.community.name)
        assertEquals(900, info.community.subscribers)
        assertTrue(info.isSubscribed)
        assertEquals("Rules: be kind", info.sidebar)
        assertEquals(12, info.activeUsers)
        assertEquals(1685577600, info.createdUtc)
    }

    @Test
    fun moderatorsUseQualifiedNames() {
        assertEquals(listOf("alice", "bob@lemmy.ml"), mapper.moderators(response))
    }
}
