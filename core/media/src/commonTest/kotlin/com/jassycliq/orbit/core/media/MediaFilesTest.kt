package com.jassycliq.orbit.core.media

import com.jassycliq.orbit.core.model.SaveKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MediaFilesTest {
    @Test
    fun namesFilesFromTheUrlAndMime() {
        assertEquals("abc.jpg", mediaFileName("https://i.redd.it/abc.jpg", SaveKind.Image, null))
        assertEquals("abc.png", mediaFileName("https://i.redd.it/abc.jpg", SaveKind.Image, "image/png; charset=binary"))
        assertEquals("vid123.mp4", mediaFileName("https://v.redd.it/vid123/DASH_720.mp4?source=fallback", SaveKind.Video, null))
        assertEquals("one.jpg", mediaFileName("https://preview.redd.it/one.jpeg?width=1080&format=pjpg", SaveKind.Image, null))
        assertEquals("orbit.mp4", mediaFileName("https://example.com/", SaveKind.Gif, null))
    }

    @Test
    fun mimeTypesFollowTheExtension() {
        assertEquals("video/mp4", mimeTypeOf("a.mp4"))
        assertEquals("image/gif", mimeTypeOf("a.gif"))
        assertEquals("image/jpeg", mimeTypeOf("a.jpg"))
    }

    @Test
    fun audioCandidatesOnlyForRedditVideo() {
        val candidates = redditAudioCandidates("https://v.redd.it/vid123/DASH_720.mp4?source=fallback")
        assertEquals("https://v.redd.it/vid123/DASH_AUDIO_128.mp4", candidates.first())
        assertTrue(candidates.all { it.startsWith("https://v.redd.it/vid123/") })
        assertTrue(redditAudioCandidates("https://i.imgur.com/x.mp4").isEmpty())
    }

    @Test
    fun sharesShortRedditVideoLinks() {
        assertEquals("https://v.redd.it/vid123", shareableMediaUrl("https://v.redd.it/vid123/DASH_720.mp4?source=fallback"))
        assertEquals("https://i.redd.it/a.jpg", shareableMediaUrl("https://i.redd.it/a.jpg"))
    }
}
