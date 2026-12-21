package com.jassycliq.orbit.data.lemmy

import com.jassycliq.orbit.core.model.LinkTarget
import com.jassycliq.orbit.core.model.SourceFeature
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LemmyLinksTest {
    private val base = "https://lemmy.world"

    @Test
    fun thisInstancesLinksOpenInOrbit() {
        assertEquals(LinkTarget.Post("123"), LemmyLinks.route("https://lemmy.world/post/123", base))
        assertEquals(LinkTarget.Post("123", "456"), LemmyLinks.route("https://Lemmy.World/post/123/456?x=1", base))
        assertEquals(LinkTarget.Subreddit("technology"), LemmyLinks.route("https://lemmy.world/c/technology", base))
        assertEquals(LinkTarget.Subreddit("linux@lemmy.ml"), LemmyLinks.route("https://lemmy.world/c/linux@lemmy.ml", base))
        assertEquals(LinkTarget.User("alice"), LemmyLinks.route("https://lemmy.world/u/alice", base))
        // Relative links in markdown are on this instance.
        assertEquals(LinkTarget.Post("9"), LemmyLinks.route("/post/9", base))
    }

    @Test
    fun otherInstancesAndBareCommentsNeedALookup() {
        assertIs<LinkTarget.ShareLink>(LemmyLinks.route("https://lemmy.ml/post/42", base))
        assertIs<LinkTarget.ShareLink>(LemmyLinks.route("https://lemmy.ml/c/linux", base))
        assertIs<LinkTarget.ShareLink>(LemmyLinks.route("https://lemmy.world/comment/77", base))
    }

    @Test
    fun redditAndOrdinaryPagesGoToTheBrowser() {
        assertIs<LinkTarget.External>(LemmyLinks.route("https://www.reddit.com/r/pics/comments/abc/title/", base))
        assertIs<LinkTarget.External>(LemmyLinks.route("https://example.com/post/about", base))
        assertIs<LinkTarget.External>(LemmyLinks.route("https://lemmy.world/settings", base))
    }

    @Test
    fun mediaStillOpensInTheViewer() {
        assertIs<LinkTarget.Image>(LemmyLinks.route("https://lemmy.world/pictrs/image/abc.jpeg", base))
        assertIs<LinkTarget.Image>(LemmyLinks.route("https://i.imgur.com/abc.png", base))
    }

    @Test
    fun resolvedObjectsBecomeLocalLinks() {
        val mapper = LemmyJson(base)
        fun resolved(json: String): JsonObject = Json.parseToJsonElement(json).jsonObject
        assertEquals(
            "$base/post/5/9",
            LemmyLinks.resolvedUrl(base, resolved("""{"comment":{"comment":{"id":9},"post":{"id":5}}}"""), mapper),
        )
        assertEquals("$base/post/5", LemmyLinks.resolvedUrl(base, resolved("""{"post":{"post":{"id":5}}}"""), mapper))
        assertEquals(
            "$base/c/linux@lemmy.ml",
            LemmyLinks.resolvedUrl(base, resolved("""{"community":{"community":{"name":"linux","actor_id":"https://lemmy.ml/c/linux"}}}"""), mapper),
        )
        assertNull(LemmyLinks.resolvedUrl(base, resolved("{}"), mapper))
    }

    @Test
    fun instancesWithDownvotesOffDropThem() {
        fun site(enabled: Boolean) = Json.parseToJsonElement("""{"site_view":{"local_site":{"enable_downvotes":$enabled}}}""").jsonObject
        assertFalse(SourceFeature.Downvote in lemmyCapabilities(LemmyCapabilities, site(false)))
        assertTrue(SourceFeature.Downvote in lemmyCapabilities(LemmyCapabilities, site(true)))
        assertTrue(SourceFeature.Downvote in lemmyCapabilities(LemmyCapabilities, null))
        assertTrue(SourceFeature.Vote in lemmyCapabilities(LemmyCapabilities, site(false)))
    }
}
