package com.jassycliq.orbit.data.reddit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

class RedditCommunityJsonTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesAbout() {
        val info = RedditCommunityJson.about(
            json.parseToJsonElement(
                """
                {"kind":"t5","data":{"display_name":"Kotlin","title":"Kotlin","subscribers":12345,"over18":false,
                  "public_description":"Short","description":"## Sidebar","user_is_subscriber":true,
                  "banner_background_image":"https://styles.redditmedia.com/b.png?width=1","active_user_count":42,
                  "created_utc":1600000000.0,"community_icon":"https://styles.redditmedia.com/i.png?x=1"}}
                """.trimIndent(),
            ),
        )
        assertEquals("Kotlin", info.community.name)
        assertTrue(info.isSubscribed)
        assertEquals("## Sidebar", info.sidebar)
        assertEquals("https://styles.redditmedia.com/b.png", info.bannerUrl)
        assertEquals(42, info.activeUsers)
        assertEquals(1600000000, info.createdUtc)
    }

    @Test
    fun parsesRulesAndModerators() {
        val rules = RedditCommunityJson.rules(
            json.parseToJsonElement("""{"rules":[{"short_name":"Be nice","description":"No insults"},{"short_name":""}]}"""),
        )
        assertEquals(1, rules.size)
        assertEquals("Be nice", rules[0].title)
        val mods = RedditCommunityJson.moderators(
            json.parseToJsonElement("""{"kind":"UserList","data":{"children":[{"name":"alice"},{"name":"bob"}]}}"""),
        )
        assertEquals(listOf("alice", "bob"), mods)
    }

    @Test
    fun parsesMultisSortedByName() {
        val multis = RedditCommunityJson.multireddits(
            json.parseToJsonElement(
                """
                [{"kind":"LabeledMulti","data":{"name":"tech","display_name":"Tech","path":"/user/me/m/tech/",
                   "subreddits":[{"name":"kotlin"},{"name":"android"}],"icon_url":"https://www.redditstatic.com/icon.png"}},
                 {"kind":"LabeledMulti","data":{"name":"art","display_name":"art","path":"/user/me/m/art/","subreddits":[]}}]
                """.trimIndent(),
            ),
        )
        assertEquals(listOf("art", "Tech"), multis.map { it.name })
        assertEquals("kotlin+android", multis[1].feed)
        assertEquals("/user/me/m/tech/", multis[1].path)
    }
}
