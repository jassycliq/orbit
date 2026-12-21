package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MediaLinksTest {
    @Test
    fun imgurAlbumsAndGalleries() {
        assertEquals("AbC12dE", MediaLinks.imgurAlbumId("https://imgur.com/a/AbC12dE"))
        assertEquals("AbC12dE", MediaLinks.imgurAlbumId("https://m.imgur.com/gallery/AbC12dE?foo=1"))
        assertEquals("AbC12dE", MediaLinks.imgurAlbumId("https://imgur.com/gallery/my-cat-does-a-thing-AbC12dE"))
        assertEquals(HostedMedia(MediaHost.ImgurAlbum, "XyZ987"), MediaLinks.hosted("http://www.imgur.com/t/cats/XyZ987/"))
        assertNull(MediaLinks.imgurAlbumId("https://i.imgur.com/AbC12dE.jpg"))
        assertNull(MediaLinks.imgurAlbumId("https://imgur.com/a/"))
        assertNull(MediaLinks.imgurAlbumId("https://notimgur.com/a/AbC12dE"))
        assertNull(MediaLinks.imgurAlbumId("imgur.com/a/AbC12dE"))
    }

    @Test
    fun redGifsAndStreamable() {
        val cat = HostedMedia(MediaHost.RedGifs, "happyfluffycat")
        assertEquals(cat, MediaLinks.hosted("https://www.redgifs.com/watch/happyfluffycat"))
        assertEquals(cat, MediaLinks.hosted("https://redgifs.com/ifr/HappyFluffyCat"))
        assertEquals(cat, MediaLinks.hosted("https://i.redgifs.com/i/happyfluffycat.jpg"))
        assertEquals(cat, MediaLinks.hosted("https://v3.redgifs.com/watch/happyfluffycat#rel=user"))
        assertEquals(HostedMedia(MediaHost.Streamable, "abc12"), MediaLinks.hosted("https://streamable.com/abc12"))
        assertEquals(HostedMedia(MediaHost.Streamable, "abc12"), MediaLinks.hosted("https://streamable.com/e/abc12?autoplay=1"))
        assertNull(MediaLinks.hosted("https://www.redgifs.com/users/someone"))
        assertNull(MediaLinks.hosted("https://streamable.com/"))
    }

    @Test
    fun directFiles() {
        assertEquals(LinkTarget.Video("https://i.imgur.com/AbC12dE.mp4", isGif = true), MediaLinks.direct("https://i.imgur.com/AbC12dE.gifv"))
        assertEquals(LinkTarget.Image("https://i.imgur.com/AbC12dE.jpg"), MediaLinks.direct("https://imgur.com/AbC12dE"))
        val giphy = LinkTarget.Video("https://media.giphy.com/media/3o7TKSjRrfIPjeiVyM/giphy.mp4", isGif = true)
        assertEquals(giphy, MediaLinks.direct("https://giphy.com/gifs/cat-funny-3o7TKSjRrfIPjeiVyM"))
        assertEquals(giphy, MediaLinks.direct("https://media2.giphy.com/media/3o7TKSjRrfIPjeiVyM/giphy.gif"))
        assertEquals(giphy, MediaLinks.direct("https://i.giphy.com/3o7TKSjRrfIPjeiVyM.webp"))
        assertEquals(LinkTarget.Video("https://example.com/clip.mp4", isGif = false), MediaLinks.direct("https://example.com/clip.mp4"))
        assertNull(MediaLinks.direct("https://imgur.com/upload"))
        assertNull(MediaLinks.direct("https://example.com/page"))
    }

    @Test
    fun youTubeLinks() {
        assertEquals("dQw4w9WgXcQ", MediaLinks.youTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", MediaLinks.youTubeVideoId("https://m.youtube.com/watch?feature=share&v=dQw4w9WgXcQ&t=42"))
        assertEquals("dQw4w9WgXcQ", MediaLinks.youTubeVideoId("https://youtu.be/dQw4w9WgXcQ?t=10"))
        assertEquals("dQw4w9WgXcQ", MediaLinks.youTubeVideoId("https://youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", MediaLinks.youTubeVideoId("https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ"))
        assertTrue(MediaLinks.isYouTube("https://music.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertNull(MediaLinks.youTubeVideoId("https://www.youtube.com/@channel"))
        assertNull(MediaLinks.youTubeVideoId("https://www.youtube.com/watch?list=PL123"))
        assertNull(MediaLinks.youTubeVideoId("https://youtu.be/short"))
        assertNull(MediaLinks.youTubeVideoId("https://example.com/watch?v=dQw4w9WgXcQ"))
    }

    @Test
    fun animatedImagesAreGifFilesOrGifContent() {
        assertTrue(MediaLinks.isAnimatedImage("https://media.example/posts/Qc/40/Qc40.gif"))
        assertTrue(MediaLinks.isAnimatedImage("https://media.example/a.GIF?width=300#x"))
        assertTrue(MediaLinks.isAnimatedImage("https://lemmy.world/pictrs/image/abc", "image/gif; charset=binary"))
        assertFalse(MediaLinks.isAnimatedImage("https://media.example/a.jpg"))
        assertFalse(MediaLinks.isAnimatedImage("https://media.example/a.gifv"))
        assertFalse(MediaLinks.isAnimatedImage("https://media.example/a", "image/*"))
    }
}
