package com.jassycliq.orbit.data.lemmy

import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.InboxItem
import com.jassycliq.orbit.core.model.LinkTarget
import com.jassycliq.orbit.core.model.HostedMedia
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.core.model.MediaStill
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.posterlessStill
import com.jassycliq.orbit.core.model.previewImageUrl
import com.jassycliq.orbit.core.model.rowThumbnailUrl
import com.jassycliq.orbit.core.model.SourceFeature
import com.jassycliq.orbit.core.model.SourceKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** PieFed's `/api/alpha` through the Lemmy source: answers trimmed from piefed.social (PieFed 1.9). */
class PieFedTest {
    private val mapper = LemmyJson("https://piefed.social")

    private fun obj(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    private val postView = obj(
        """
        {"post": {"id": 2752692, "user_id": 175698, "community_id": 239, "title": "Economic priorities", "sticky": false,
                  "published": "2026-12-20T21:44:35.514327Z", "nsfw": false, "post_type": "Image",
                  "url": "https://lemmy.today/pictrs/image/5bb5d76b",
                  "thumbnail_url": "https://media.piefed.social/posts/Zl/g1/Zlg1EOJjavmn4FB.webp"},
         "counts": {"post_id": 2752692, "comments": 89, "score": 942, "upvotes": 943, "downvotes": 1},
         "saved": false, "my_vote": 1,
         "creator": {"id": 175698, "user_name": "TrackShovel", "title": "TrackShovel", "actor_id": "https://lemmy.today/u/TrackShovel"},
         "community": {"id": 239, "name": "microblogmemes", "title": "Microblog Memes", "nsfw": false, "actor_id": "https://lemmy.world/c/microblogmemes"}}
        """,
    )

    @Test
    fun dialectPicksTheApi() {
        assertEquals(LemmyDialect.PieFed, LemmyDialect.of(SourceKind.PieFed))
        assertEquals(LemmyDialect.Lemmy, LemmyDialect.of(SourceKind.Lemmy))
        assertEquals(
            "https://piefed.social/api/alpha/post/list?sort=Hot",
            LemmyApiClient.buildUrl("https://piefed.social", LemmyDialect.PieFed.apiPath, "/post/list", mapOf("sort" to "Hot")),
        )
    }

    @Test
    fun mapsAPieFedPost() {
        val post = mapper.post(postView)
        assertEquals("Economic priorities", post.title)
        assertEquals("TrackShovel@lemmy.today", post.author)
        assertEquals("microblogmemes@lemmy.world", post.subreddit)
        assertEquals(942, post.score)
        assertEquals(89, post.commentCount)
        assertEquals("https://piefed.social/post/2752692", post.permalink)
        // post_type stands in for Lemmy's url_content_type, so an extensionless image still opens as one.
        assertIs<Media.Image>(post.media)
    }

    @Test
    fun mapsPieFedComments() {
        val view = obj(
            """
            {"comment": {"id": 14231225, "user_id": 7, "post_id": 2752692, "body": "Nice", "path": "0.14231214.14231225",
                         "published": "2026-12-21T08:45:38.856258Z", "deleted": false, "removed": false, "distinguished": false},
             "creator": {"id": 7, "user_name": "bob", "actor_id": "https://piefed.social/u/bob"},
             "post": {"id": 2752692, "user_id": 7, "title": "Economic priorities"},
             "community": {"id": 239, "name": "microblogmemes", "actor_id": "https://lemmy.world/c/microblogmemes"},
             "counts": {"score": 3, "child_count": 0}, "saved": false,
             "comment_reply": {"id": 55, "comment_id": 14231225, "read": false, "recipient_id": 1}}
            """,
        )
        val comment = mapper.comment(view, depth = 0)
        assertEquals("Nice", comment.body)
        assertEquals("bob", comment.author)
        assertTrue(comment.isSubmitter)
        // Comment links (Share comment link) use PieFed's /comment/<id> route on the instance.
        assertTrue(comment.webUrl!!.endsWith("/comment/14231225"))
        // PieFed lists mentions as reply views; the row still keeps the reply record's id for marking it read.
        val mention = mapper.commentInboxItem(view, mention = true)
        assertEquals(InboxItem.Kind.Mention, mention.kind)
        assertEquals(55, InboxIds.mentionId(mention.id))
        assertEquals("Economic priorities", mention.postTitle)
        assertTrue(mention.isUnread)
    }

    @Test
    fun mapsPieFedPeopleAndCommunities() {
        val profile = mapper.profile(obj("""{"person": {"id": 1, "user_name": "rimu", "about": "PieFed dev", "actor_id": "https://piefed.social/u/rimu"}}"""))
        assertEquals("rimu", profile.name)
        assertEquals("PieFed dev", profile.description)
        val community = mapper.community(
            obj("""{"community": {"name": "piefed_meta", "title": "PieFed Meta", "actor_id": "https://piefed.social/c/piefed_meta"}, "counts": {"subscriptions_count": 1200}}"""),
        )
        assertEquals("piefed_meta", community.name)
        assertEquals(1200L, community.subscribers)
    }

    @Test
    fun capabilitiesFollowPieFed() {
        val base = LemmyDialect.PieFed.capabilities
        assertFalse(FeedSort.Controversial in base.feedSorts)
        assertFalse(ProfileSort.Controversial in base.profileSorts)
        assertTrue(FeedSort.Controversial in LemmyDialect.Lemmy.capabilities.feedSorts)
        // PieFed's /api/alpha has post/comment/private_message report like Lemmy's v3.
        assertTrue(base.canReport)
        val noDownvotes = obj("""{"site": {"name": "PieFed", "enable_downvotes": false}, "version": "1.9.8"}""")
        assertFalse(SourceFeature.Downvote in lemmyCapabilities(base, noDownvotes))
        assertTrue(SourceFeature.Vote in lemmyCapabilities(base, noDownvotes))
    }

    @Test
    fun routesPieFedPostLinks() {
        assertEquals(LinkTarget.Post("123"), LemmyLinks.route("https://piefed.social/c/piefed_meta/p/123/some-title", "https://piefed.social"))
        assertEquals(LinkTarget.Subreddit("piefed_meta"), LemmyLinks.route("https://piefed.social/c/piefed_meta", "https://piefed.social"))
        assertEquals(LinkTarget.ShareLink("https://piefed.world/c/x/p/9/t"), LemmyLinks.route("https://piefed.world/c/x/p/9/t", "https://piefed.social"))
    }

    @Test
    fun aGifImagePostIsAnAnimatedImageWithItsSize() {
        // PieFed's own upload of a GIF: post_type Image, the .gif file as both url and thumbnail, and its size.
        val view = obj(
            """
            {"post": {"id": 1046261, "user_id": 85986, "community_id": 6843, "title": "A GIF", "nsfw": false,
                      "published": "2026-12-21T15:37:29.457705Z", "post_type": "Image",
                      "url": "https://media.piefed.social/file/posts/Qc/40/Qc40iXZmHxCBzff.gif",
                      "thumbnail_url": "https://media.piefed.social/file/posts/Qc/40/Qc40iXZmHxCBzff.gif",
                      "image_details": {"height": 169, "width": 300}},
             "counts": {"post_id": 1046261, "comments": 0, "score": 1},
             "creator": {"id": 85986, "user_name": "someone", "actor_id": "https://piefed.social/u/someone"},
             "community": {"id": 6843, "name": "gifs", "nsfw": false, "actor_id": "https://piefed.social/c/gifs"}}
            """,
        )
        val media = assertIs<Media.Image>(mapper.post(view).media)
        assertTrue(media.animated)
        assertEquals(300, media.width)
        assertEquals(169, media.height)
        // A still image post stays still.
        assertFalse(assertIs<Media.Image>(mapper.post(postView).media).animated)
    }

    @Test
    fun aVideoLinkWithNoThumbnailOffersItsFileForAFrame() {
        // A PieFed Video post linking a RedGIFs .mp4: no thumbnail_url and no size, so the feed has no image to show.
        val view = obj(
            """
            {"post": {"id": 1045300, "user_id": 95371, "community_id": 9908, "title": "A video", "nsfw": true,
                      "published": "2026-12-21T15:43:13.181175Z", "post_type": "Video",
                      "url": "https://media.redgifs.com/DrearyIdenticalBighornsheep.mp4"},
             "counts": {"post_id": 1045300, "comments": 0, "score": 1},
             "creator": {"id": 95371, "user_name": "someone", "actor_id": "https://fedinsfw.app/u/someone"},
             "community": {"id": 9908, "name": "videos", "nsfw": true, "actor_id": "https://fedinsfw.app/c/videos"}}
            """,
        )
        val post = mapper.post(view)
        val media = assertIs<Media.Video>(post.media)
        assertNull(post.thumbnailUrl)
        assertNull(media.previewImageUrl())
        assertEquals(MediaStill.VideoFrame("https://media.redgifs.com/DrearyIdenticalBighornsheep.mp4"), media.posterlessStill())
    }

    private fun videoPost(url: String) = mapper.post(
        obj("""{"post": {"id": 1046850, "user_id": 48619, "title": "A video", "nsfw": true, "post_type": "Video", "url": "$url"}}"""),
    )

    @Test
    fun aHostPageWithNoThumbnailOffersItsHostsCover() {
        val post = videoPost("https://www.redgifs.com/watch/someexampleanimal")
        assertNull(post.thumbnailUrl)
        assertNull(post.media.previewImageUrl())
        assertEquals(MediaStill.HostedCover(HostedMedia(MediaHost.RedGifs, "someexampleanimal")), post.media.posterlessStill())
    }

    @Test
    fun aVideoPostLinkingAPageIsALinkNotAFileToPlay() {
        // PieFed marks YouTube and PeerTube pages as Video posts too.
        assertIs<Media.Link>(videoPost("https://www.youtube.com/watch?v=dQw4w9WgXcQ").media)
        assertIs<Media.Link>(videoPost("https://tilvids.com/w/abc").media)
    }

    @Test
    fun aGalleryPostOpensItsImagesNotItsOwnPage() {
        // PieFed's gallery post: post_type Gallery, url = the post's own page, the images in `gallery`.
        val view = obj(
            """
            {"post": {"id": 1045486, "user_id": 95371, "community_id": 6136, "title": "A gallery", "nsfw": true,
                      "published": "2026-12-21T16:44:15.466937Z", "post_type": "Gallery",
                      "url": "https://piefed.example/c/pics/p/1045486/a-gallery",
                      "thumbnail_url": "https://media.piefed.example/posts/hT/Yd/cover.webp",
                      "gallery": ["https://media.piefed.example/posts/wp/96/one.jpg",
                                  "https://media.piefed.example/posts/Bk/Ly/two.jpg",
                                  "https://media.piefed.example/posts/aB/0t/three.gif"]},
             "counts": {"post_id": 1045486, "comments": 0, "score": 1},
             "creator": {"id": 95371, "user_name": "someone", "actor_id": "https://piefed.example/u/someone"},
             "community": {"id": 6136, "name": "pics", "nsfw": true, "actor_id": "https://piefed.example/c/pics"}}
            """,
        )
        val post = mapper.post(view)
        val gallery = assertIs<Media.Gallery>(post.media)
        assertEquals(
            listOf(
                "https://media.piefed.example/posts/wp/96/one.jpg",
                "https://media.piefed.example/posts/Bk/Ly/two.jpg",
                "https://media.piefed.example/posts/aB/0t/three.gif",
            ),
            gallery.images.map { it.url },
        )
        // The thumbnail is a stitched collage: it is no image's preview, so neither the row nor the viewer opens on it.
        assertTrue(gallery.images.all { it.previewUrl == null })
        assertEquals("https://media.piefed.example/posts/wp/96/one.jpg", gallery.rowThumbnailUrl(post.thumbnailUrl))
        assertTrue(gallery.images.last().animated)
        assertTrue(gallery.captions.isEmpty())
    }
}
