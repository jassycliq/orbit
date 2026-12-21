package com.jassycliq.orbit.data.reddit

import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.core.model.VoteDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class RedditJsonTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun parsesListingWithImageAndGalleryAndVideo() {
        val page = RedditJson.postListing(json.parseToJsonElement(LISTING))
        assertEquals("t3_next", page.after)
        assertEquals(3, page.items.size)

        val image = page.items[0]
        assertEquals("A picture", image.title)
        assertEquals(VoteDirection.Up, image.vote)
        assertEquals(0.97f, image.upvoteRatio)
        assertEquals(1_700_003_600L, image.editedUtcSeconds)
        // `edited: false` (or missing) means never edited.
        assertEquals(null, page.items[1].editedUtcSeconds)
        val media = assertIs<Media.Image>(image.media)
        assertEquals("https://i.redd.it/abc.jpg", media.url)
        assertEquals("https://preview.redd.it/abc-640.jpg", media.previewUrl)

        val gallery = assertIs<Media.Gallery>(page.items[1].media)
        assertEquals(listOf("https://i.redd.it/one.jpg", "https://i.redd.it/two.png", "https://i.redd.it/three.gif"), gallery.images.map { it.url })
        // Animated gallery items only have a GIF link: they play as animated images.
        assertEquals(listOf(false, false, true), gallery.images.map { it.animated })
        assertEquals("first", gallery.captions[0])

        val video = assertIs<Media.Video>(page.items[2].media)
        assertEquals("https://v.redd.it/vid/DASH_720.mp4", video.url)
        assertTrue(!video.isGif)
    }

    @Test
    fun offSiteVideoHostsUseRedditsTranscode() {
        val data = json.parseToJsonElement(
            """
            {"url":"https://www.redgifs.com/watch/abc","preview":{"images":[],
              "reddit_video_preview":{"fallback_url":"https://v.redd.it/t/DASH_480.mp4","hls_url":"https://v.redd.it/t/HLS.m3u8",
                "width":480,"height":854,"is_gif":true}}}
            """.trimIndent(),
        ).jsonObject
        val video = assertIs<Media.Video>(RedditJson.media(data, "https://www.redgifs.com/watch/abc", isSelf = false))
        assertEquals("https://v.redd.it/t/DASH_480.mp4", video.url)
        assertEquals("https://v.redd.it/t/HLS.m3u8", video.hlsUrl)
        assertTrue(video.isGif)
    }

    @Test
    fun imgurAlbumsBecomeAlbumsWithTheCoverPreview() {
        val data = json.parseToJsonElement(
            """
            {"url":"https://imgur.com/a/AbC12dE","preview":{"images":[{"source":{"url":"https://external-preview.redd.it/cover.jpg",
              "width":1200,"height":800},"resolutions":[]}]}}
            """.trimIndent(),
        ).jsonObject
        val album = assertIs<Media.Hosted>(RedditJson.media(data, "https://imgur.com/a/AbC12dE", isSelf = false))
        assertEquals(MediaHost.ImgurAlbum, album.host)
        assertEquals("AbC12dE", album.id)
        assertEquals(1200, album.width)
        assertEquals(800, album.height)
    }

    @Test
    fun redGifsWithoutATranscodeLoadFromRedGifs() {
        val data = json.parseToJsonElement("""{"url":"https://www.redgifs.com/watch/happyfluffycat"}""").jsonObject
        val hosted = assertIs<Media.Hosted>(RedditJson.media(data, "https://www.redgifs.com/watch/happyfluffycat", isSelf = false))
        assertEquals(MediaHost.RedGifs, hosted.host)
        assertEquals("happyfluffycat", hosted.id)
    }

    @Test
    fun crosspostsShowTheOriginalsMedia() {
        val data = json.parseToJsonElement(
            """{"url":"/r/a/comments/x/t/","crosspost_parent_list":[{"url":"https://i.redd.it/orig.png","is_self":false,"post_hint":"image"}]}""",
        ).jsonObject
        assertEquals("https://i.redd.it/orig.png", assertIs<Media.Image>(RedditJson.media(data, "/r/a/comments/x/t/", isSelf = false)).url)
    }

    @Test
    fun imgurPagesAndGiphyPlayDirectly() {
        val page = RedditJson.media(json.parseToJsonElement("{}").jsonObject, "https://imgur.com/AbC12dE", isSelf = false)
        assertEquals("https://i.imgur.com/AbC12dE.jpg", assertIs<Media.Image>(page).url)
        val giphy = RedditJson.media(json.parseToJsonElement("{}").jsonObject, "https://giphy.com/gifs/cat-3o7TKSjRrfIPjeiVyM", isSelf = false)
        assertTrue(assertIs<Media.Video>(giphy).isGif)
    }

    @Test
    fun readsTheSuggestedCommentSort() {
        fun thread(suggested: String?): kotlinx.serialization.json.JsonElement {
            val field = suggested?.let { ",\"suggested_sort\":\"$it\"" }.orEmpty()
            return json.parseToJsonElement("[{\"data\":{\"children\":[{\"kind\":\"t3\",\"data\":{\"id\":\"p\"$field}}]}},{\"data\":{\"children\":[]}}]")
        }
        assertEquals(CommentSort.QA, RedditJson.suggestedSort(thread("qa")))
        assertEquals(CommentSort.Confidence, RedditJson.suggestedSort(thread("confidence")))
        assertEquals(CommentSort.Live, RedditJson.suggestedSort(thread("live")))
        assertEquals(null, RedditJson.suggestedSort(thread(null)))
        assertEquals(null, RedditJson.suggestedSort(thread("blank")))
    }

    @Test
    fun parsesNestedCommentsAndMoreStubs() {
        val (post, comments) = RedditJson.postWithComments(json.parseToJsonElement(COMMENTS))
        assertEquals("p1", post.id)
        val top = assertIs<CommentNode.Comment>(comments[0])
        assertEquals("op", top.author)
        assertTrue(top.isSubmitter)
        val reply = assertIs<CommentNode.Comment>(top.replies[0])
        assertEquals(1, reply.depth)
        // `edited` is the edit time, or false when never edited.
        assertEquals(1_700_000_100L, top.editedUtcSeconds)
        assertEquals(null, reply.editedUtcSeconds)
        val more = assertIs<CommentNode.More>(comments[1])
        assertEquals(listOf("x1", "x2"), more.childIds)
    }

    @Test
    fun readsFirstCommentParentForContextView() {
        assertEquals("t1_up", RedditJson.firstCommentParentId(json.parseToJsonElement(COMMENTS)))
    }

    @Test
    fun rebuildsMoreChildrenTree() {
        val nodes = RedditJson.moreChildren(json.parseToJsonElement(MORE_CHILDREN), baseDepth = 0, opAuthor = "")
        assertEquals(listOf("x1"), nodes.map { it.id })
        val child = (nodes[0] as CommentNode.Comment).replies.single()
        assertEquals("x2", child.id)
    }

    @Test
    fun urlsGoToOauthHostAndDropNullParams() {
        assertEquals(
            "https://oauth.reddit.com/r/android/hot?limit=50&raw_json=1",
            RedditApiClient.buildUrl("/r/android/hot", mapOf("limit" to "50", "after" to null)),
        )
    }

    @Test
    fun parsesPostedCommentAndEditAndSubmitResponses() {
        val posted = RedditJson.postedComment(
            json.parseToJsonElement(
                """{"json":{"errors":[],"data":{"things":[{"kind":"t1","data":{"id":"new1","author":"me",
                "body":"**hi**","score":1,"likes":true,"created_utc":1700000000.0,"parent_id":"t3_p1"}}]}}}""",
            ),
        )
        assertEquals("new1", posted.id)
        assertEquals("**hi**", posted.body)
        assertEquals(VoteDirection.Up, posted.vote)

        val edited = RedditJson.editedText(
            json.parseToJsonElement("""{"json":{"errors":[],"data":{"things":[{"kind":"t3","data":{"selftext":"new text"}}]}}}"""),
        )
        assertEquals("new text", edited)

        assertEquals("abc", RedditJson.submittedPostId(json.parseToJsonElement("""{"json":{"errors":[],"data":{"id":"abc","name":"t3_abc"}}}""")))
        assertEquals(
            "xyz",
            RedditJson.submittedPostId(json.parseToJsonElement("""{"json":{"errors":[],"data":{"url":"https://www.reddit.com/r/a/comments/xyz/t/"}}}""")),
        )
    }

    @Test
    fun surfacesRedditErrorMessages() {
        val error = assertFailsWith<RedditApiException> {
            RedditJson.submittedPostId(
                json.parseToJsonElement("""{"json":{"errors":[["SUBREDDIT_NOEXIST","that subreddit doesn't exist","sr"]]}}"""),
            )
        }
        assertEquals("That subreddit doesn't exist", error.message)
    }

    private companion object {
        val LISTING = """
        {"kind":"Listing","data":{"after":"t3_next","children":[
          {"kind":"t3","data":{"id":"a","title":"A picture","author":"u1","subreddit":"pics","score":10,
            "num_comments":2,"created_utc":1700000000.0,"permalink":"/r/pics/comments/a/","url":"https://i.redd.it/abc.jpg",
            "domain":"i.redd.it","selftext":"","is_self":false,"over_18":false,"spoiler":false,"stickied":false,
            "likes":true,"saved":false,"thumbnail":"https://b.thumbs.redditmedia.com/t.jpg","post_hint":"image",
            "upvote_ratio":0.97,"edited":1700003600.0,
            "preview":{"images":[{"source":{"url":"https://i.redd.it/abc.jpg","width":2000,"height":1000},
              "resolutions":[{"url":"https://preview.redd.it/abc-320.jpg","width":320,"height":160},
                             {"url":"https://preview.redd.it/abc-640.jpg","width":640,"height":320}]}]}}},
          {"kind":"t3","data":{"id":"b","title":"Gallery","author":"u2","subreddit":"pics","score":1,"num_comments":0,
            "created_utc":1700000000,"permalink":"/r/pics/comments/b/","url":"https://www.reddit.com/gallery/b",
            "domain":"reddit.com","is_self":false,"is_gallery":true,"likes":null,"thumbnail":"self",
            "gallery_data":{"items":[{"media_id":"one","caption":"first"},{"media_id":"two"},{"media_id":"three"}]},
            "media_metadata":{
              "one":{"status":"valid","s":{"u":"https://i.redd.it/one.jpg","x":1000,"y":800},"p":[]},
              "two":{"status":"valid","s":{"u":"https://i.redd.it/two.png","x":800,"y":800},"p":[]},
              "three":{"status":"valid","e":"AnimatedImage","s":{"gif":"https://i.redd.it/three.gif","mp4":"https://i.redd.it/three.mp4","x":400,"y":300},"p":[]}}}},
          {"kind":"t3","data":{"id":"c","title":"Video","author":"u3","subreddit":"videos","score":5,"num_comments":0,
            "created_utc":1700000000,"permalink":"/r/videos/comments/c/","url":"https://v.redd.it/vid","domain":"v.redd.it",
            "is_self":false,"likes":false,"is_video":true,
            "secure_media":{"reddit_video":{"fallback_url":"https://v.redd.it/vid/DASH_720.mp4","hls_url":"https://v.redd.it/vid/HLS.m3u8",
              "width":1280,"height":720,"is_gif":false}}}}
        ]}}
        """.trimIndent()

        val COMMENTS = """
        [{"kind":"Listing","data":{"after":null,"children":[{"kind":"t3","data":{"id":"p1","title":"T","author":"op",
          "subreddit":"s","score":1,"num_comments":3,"created_utc":1,"permalink":"/p","url":"https://x","is_self":true,"selftext":"hi"}}]}},
         {"kind":"Listing","data":{"children":[
           {"kind":"t1","data":{"id":"c1","parent_id":"t1_up","author":"op","body":"top","score":3,"created_utc":1,"edited":1700000100.0,"depth":0,
             "replies":{"kind":"Listing","data":{"children":[
               {"kind":"t1","data":{"id":"c2","author":"r","body":"reply","score":1,"created_utc":2,"edited":false,"depth":1,"replies":""}}]}}}},
           {"kind":"more","data":{"id":"m1","parent_id":"t3_p1","count":2,"depth":0,"children":["x1","x2"]}}
         ]}}]
        """.trimIndent()

        val MORE_CHILDREN = """
        {"json":{"errors":[],"data":{"things":[
          {"kind":"t1","data":{"id":"x1","name":"t1_x1","parent_id":"t3_p1","author":"a","body":"one","depth":0}},
          {"kind":"t1","data":{"id":"x2","name":"t1_x2","parent_id":"t1_x1","author":"b","body":"two","depth":1}}
        ]}}}
        """.trimIndent()
    }
}
