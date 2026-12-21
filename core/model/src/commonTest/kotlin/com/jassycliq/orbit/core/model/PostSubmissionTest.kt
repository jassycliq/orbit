package com.jassycliq.orbit.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PostSubmissionTest {

    @Test
    fun imagePostsNeedAnUploadedImage() {
        assertEquals(SubmissionProblem.NoImage, PostSubmission("a", "t", PostKind.Image).problem)
        assertNull(PostSubmission("a", "t", PostKind.Image, imageUrl = "https://i.imgur.com/x.jpg").problem)
    }

    @Test
    fun crosspostsNeedAPost() {
        assertEquals(SubmissionProblem.NoCrosspost, PostSubmission("a", "t", PostKind.Crosspost).problem)
        assertNull(PostSubmission("a", "t", PostKind.Crosspost, crosspostOf = ContentRef.Post("abc")).problem)
    }

    @Test
    fun requiredFlairIsChecked() {
        val post = PostSubmission("r/pics", "t", PostKind.Text, isFlairRequired = true)
        assertEquals(SubmissionProblem.FlairRequired, post.problem)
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
