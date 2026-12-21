package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MediaSaveTest {
    private val image = Media.Image("https://i.redd.it/a.jpg", 10, 10)

    @Test
    fun kindsFollowApollosLabels() {
        assertEquals(SaveKind.Image, image.saveKind())
        assertEquals(SaveKind.Gif, image.copy(animated = true).saveKind())
        assertEquals(listOf(SaveRequest(image.url, SaveKind.Gif)), image.copy(animated = true).directSaveRequests())
        assertEquals(SaveKind.Gif, Media.Video("u", null, 1, 1, null, isGif = true).saveKind())
        assertEquals(SaveKind.Video, Media.Video("u", "h", 1, 1, null, isGif = false).saveKind())
        assertEquals(SaveKind.Gif, Media.Hosted("u", MediaHost.RedGifs, "id", null, 0, 0).saveKind())
        assertEquals(SaveKind.Video, Media.Hosted("u", MediaHost.Streamable, "id", null, 0, 0).saveKind())
        assertNull(Media.Link("u", null).saveKind())
        assertNull(Media.None.saveKind())
    }

    @Test
    fun galleriesAndAlbumsSaveEveryImage() {
        val gallery = Media.Gallery(listOf(image, image.copy(url = "https://i.redd.it/b.jpg")))
        assertTrue(gallery.savesSeveral())
        assertEquals(listOf("https://i.redd.it/a.jpg", "https://i.redd.it/b.jpg"), gallery.directSaveRequests()?.map { it.url })
        assertTrue(Media.Hosted("u", MediaHost.ImgurAlbum, "id", null, 0, 0).savesSeveral())
        assertFalse(image.savesSeveral())
    }

    @Test
    fun hostedMediaNeedsALookup() {
        assertNull(Media.Hosted("u", MediaHost.RedGifs, "id", null, 0, 0).directSaveRequests())
        assertEquals(emptyList(), Media.None.directSaveRequests())
    }

    @Test
    fun outcomeCountsEverySave() {
        assertTrue(SaveOutcome(2, 2).allSaved)
        assertFalse(SaveOutcome(1, 2).allSaved)
        assertFalse(SaveOutcome(0, 0).allSaved)
    }
}
