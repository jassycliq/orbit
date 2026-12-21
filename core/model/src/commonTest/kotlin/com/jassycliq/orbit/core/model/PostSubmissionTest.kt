package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PostSubmissionTest {

    @Test
    fun imagePostsNeedAnUploadedImage() {
        assertEquals("Add an image.", PostSubmission("a", "t", PostKind.Image).problem)
        assertNull(PostSubmission("a", "t", PostKind.Image, imageUrl = "https://i.imgur.com/x.jpg").problem)
    }

    @Test
    fun crosspostsNeedAPost() {
        assertEquals("Pick a post to crosspost.", PostSubmission("a", "t", PostKind.Crosspost).problem)
        assertNull(PostSubmission("a", "t", PostKind.Crosspost, crosspostFullname = "t3_abc").problem)
    }

    @Test
    fun requiredFlairIsChecked() {
        val post = PostSubmission("r/pics", "t", PostKind.Text, isFlairRequired = true)
        assertEquals("r/pics requires flair.", post.problem)
        assertNull(post.copy(flair = PostFlair("id", "OC")).problem)
    }

    @Test
    fun flairColorParses() {
        assertEquals(0xFF4500, FlairTemplate("a", "x", false, "#ff4500", false).backgroundRgb)
        assertNull(FlairTemplate("a", "x", false, "", false).backgroundRgb)
        assertNull(FlairTemplate("a", "x", false, "transparent", false).backgroundRgb)
    }

    @Test
    fun selectableKindsLeaveOutCrosspost() {
        assertEquals(listOf(PostKind.Text, PostKind.Link, PostKind.Image), PostKind.selectable)
    }
}
