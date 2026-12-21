package com.jassycliq.orbit.core.coil.media3

import android.app.Activity
import android.graphics.SurfaceTexture
import android.view.TextureView
import android.widget.LinearLayout
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlayerStageTest {
    private val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val window = LinearLayout(activity).also(activity::setContentView)
    private val fake = FakePlayer()
    private val stage = PlayerStage(fake.player)

    private fun place() = StagePlace(activity).also(window::addView)
    private fun StagePlace.join() = join(stage) {}
    private fun StagePlace.texture(): SurfaceTexture? = (getChildAt(0) as TextureView?)?.surfaceTexture

    @Test
    fun oneSurfaceMovesToTheNewestPlaceAndBack() {
        val row = place().apply { join() }
        val picture = row.texture()!!

        val viewer = place().apply { join() }
        assertSame(picture, viewer.texture())
        assertEquals(0, row.childCount)

        viewer.leave()
        assertSame(picture, row.texture())
        assertEquals("The player hears about its surface once", 1, fake.surfaces.size)
        assertEquals(0, fake.cleared)
    }

    @Test
    fun aCoveredPlaceLeavingDoesNotDisturbThePicture() {
        val row = place().apply { join() }
        val viewer = place().apply { join() }
        val view = viewer.getChildAt(0)
        row.leave()
        assertSame(view, viewer.getChildAt(0))
        // Recomposing a place must not move the picture either.
        viewer.join()
        assertSame(view, viewer.getChildAt(0))
    }

    @Test
    fun thePictureSurvivesHavingNoPlace() {
        val row = place().apply { join() }
        val picture = row.texture()!!
        row.leave()
        assertTrue(fake.surfaces.single().isValid)
        assertSame(picture, place().apply { join() }.texture())
    }

    @Test
    fun aFrameStaysThroughLoopsButNotIntoTheNextVideo() {
        val listener = fake.listeners.single()
        listener.onRenderedFirstFrame()
        listener.onMediaItemTransition(MediaItem.EMPTY, Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)
        assertTrue(stage.hasFrame)
        listener.onMediaItemTransition(MediaItem.EMPTY, Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED)
        assertFalse(stage.hasFrame)
    }

    // The caller takes a last frame here, so it has to come before the view is gone and only for the place on show.
    @Test
    fun aPlaceSaysWhenThePictureLeavesIt() {
        var leaving = 0
        stage.onPictureLeaving = { leaving++ }
        val row = place().apply { join() }
        val viewer = place().apply { join() }
        assertEquals("Moved to the viewer", 1, leaving)
        window.removeView(viewer)
        assertEquals("The viewer's view left the window", 2, leaving)
        viewer.leave()
        assertEquals("Said once per move", 2, leaving)
        window.removeView(row)
        assertEquals("Back in the row, then gone with it", 3, leaving)
        assertNull("Nothing drawn, nothing to copy", stage.snapshot(maxSide = 100))
    }

    @Test
    fun closingLetsGoOfEverything() {
        val row = place().apply { join() }
        stage.close()
        stage.close()
        assertFalse(fake.surfaces.single().isValid)
        assertEquals(0, row.childCount)
        assertNull(stage.current)
        assertEquals(1, fake.cleared)
        assertTrue(fake.listeners.isEmpty())
        row.leave()
    }
}
