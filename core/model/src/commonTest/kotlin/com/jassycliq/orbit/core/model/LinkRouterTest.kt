package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class LinkRouterTest {
    @Test
    fun redditLinksOpenInApp() {
        assertEquals(LinkTarget.Subreddit("Android"), LinkRouter.route("https://www.reddit.com/r/Android"))
        assertEquals(LinkTarget.Subreddit("Android"), LinkRouter.route("/r/Android/"))
        assertEquals(LinkTarget.Post("abc123"), LinkRouter.route("https://old.reddit.com/r/Android/comments/abc123/some_title/"))
        assertEquals(LinkTarget.Post("abc123", "c9", context = 3), LinkRouter.route("https://reddit.com/r/Android/comments/abc123/t/c9/?context=3"))
        assertEquals(LinkTarget.Post("xyz"), LinkRouter.route("https://redd.it/xyz"))
        assertEquals(LinkTarget.User("spez"), LinkRouter.route("https://www.reddit.com/user/spez/"))
        assertEquals(LinkTarget.User("spez"), LinkRouter.route("u/spez"))
    }

    @Test
    fun imagesOpenInTheViewer() {
        assertEquals(LinkTarget.Image("https://i.redd.it/a.png"), LinkRouter.route("https://i.redd.it/a.png"))
        assertEquals(LinkTarget.Image("https://i.imgur.com/a.jpg"), LinkRouter.route("https://i.imgur.com/a.jpg"))
        assertEquals(LinkTarget.Image("https://example.com/pic.JPEG?x=1"), LinkRouter.route("https://example.com/pic.JPEG?x=1"))
    }

    @Test
    fun mediaHostsOpenInTheViewer() {
        assertEquals(
            LinkTarget.Hosted(HostedMedia(MediaHost.ImgurAlbum, "AbC12dE"), "https://imgur.com/a/AbC12dE"),
            LinkRouter.route("https://imgur.com/a/AbC12dE"),
        )
        assertEquals(
            LinkTarget.Hosted(HostedMedia(MediaHost.RedGifs, "happyfluffycat"), "https://www.redgifs.com/watch/HappyFluffyCat"),
            LinkRouter.route("https://www.redgifs.com/watch/HappyFluffyCat"),
        )
        assertEquals(LinkTarget.Video("https://i.imgur.com/AbC12dE.mp4", isGif = true), LinkRouter.route("https://i.imgur.com/AbC12dE.gifv"))
        assertEquals(LinkTarget.Image("https://i.imgur.com/AbC12dE.jpg"), LinkRouter.route("https://imgur.com/AbC12dE"))
        assertEquals(LinkTarget.External("https://youtu.be/dQw4w9WgXcQ"), LinkRouter.route("https://youtu.be/dQw4w9WgXcQ"))
    }

    @Test
    fun everythingElseIsExternal() {
        assertEquals(LinkTarget.External("https://example.com/r/x"), LinkRouter.route("https://example.com/r/x"))
        assertEquals(LinkTarget.External("mailto:a@b.c"), LinkRouter.route("mailto:a@b.c"))
    }

    @Test
    fun submissionValidation() {
        assertEquals("Add a title.", PostSubmission("a", "", PostKind.Text).problem)
        assertEquals(null, PostSubmission("a", "t", PostKind.Text).problem)
        assertEquals("Add a link that starts with http:// or https://.", PostSubmission("a", "t", PostKind.Link, url = "x").problem)
        assertEquals("Android", PostSubmission.normalizeSubreddit(" /r/Android/ "))
    }

    @Test
    fun deepLinkShapes() {
        assertEquals(LinkTarget.Post("abc123", "c9"), LinkRouter.route("https://www.reddit.com/r/Android/comments/abc123/t/c9/"))
        assertEquals(LinkTarget.Post("p1"), LinkRouter.route("https://www.reddit.com/user/spez/comments/p1/hello/"))
        assertEquals(LinkTarget.Post("g1"), LinkRouter.route("https://www.reddit.com/gallery/g1"))
        assertEquals(LinkTarget.Post("abc"), LinkRouter.route("https://www.reddit.com/comments/abc"))
        assertEquals(LinkTarget.Subreddit("pics"), LinkRouter.route("https://www.reddit.com/r/pics/top/?t=week"))
        assertEquals(LinkTarget.External("https://www.reddit.com/r/pics/wiki/index"), LinkRouter.route("https://www.reddit.com/r/pics/wiki/index"))
        assertEquals(LinkTarget.User("spez"), LinkRouter.route("https://www.reddit.com/u/spez/submitted"))
    }

    @Test
    fun shareLinksNeedResolving() {
        assertEquals(LinkTarget.ShareLink("https://www.reddit.com/r/Android/s/AbC"), LinkRouter.route("https://www.reddit.com/r/Android/s/AbC"))
        assertEquals(LinkTarget.ShareLink("https://reddit.com/s/AbC"), LinkRouter.route("https://reddit.com/s/AbC"))
        assertEquals(LinkTarget.ShareLink("https://reddit.app.link/xyz"), LinkRouter.route("https://reddit.app.link/xyz"))
        assertEquals(LinkTarget.ShareLink("https://v.redd.it/abc123"), LinkRouter.route("https://v.redd.it/abc123"))
    }

    @Test
    fun commentContextIsClamped() {
        assertEquals(LinkTarget.Post("a", "c", context = 8), LinkRouter.route("https://www.reddit.com/r/x/comments/a/t/c/?utm=1&context=100"))
    }
}
