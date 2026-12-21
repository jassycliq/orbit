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
