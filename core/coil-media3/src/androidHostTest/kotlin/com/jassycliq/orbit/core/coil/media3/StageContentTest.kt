package com.jassycliq.orbit.core.coil.media3

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StageContentTest {
    @get:Rule
    val compose = createComposeRule()

    // What each place reports decides where AsyncMedia draws its still, so it must follow the picture.
    @Test
    fun eachPlaceKnowsWhetherItShowsTheVideo() {
        val fake = FakePlayer()
        val stage = PlayerStage(fake.player)
        var viewerOpen by mutableStateOf(false)
        val showing = HashMap<String, Boolean>()
        compose.setContent {
            Box(Modifier.size(100.dp)) {
                stage.Content(Modifier, ContentScale.Fit) { showing["row"] = it }
                if (viewerOpen) stage.Content(Modifier, ContentScale.Fit) { showing["viewer"] = it }
            }
        }
        compose.runOnIdle { assertEquals(mapOf("row" to false), showing) }
        compose.runOnUiThread { fake.listeners.single().onRenderedFirstFrame() }
        compose.runOnIdle { assertEquals(mapOf("row" to true), showing) }
        viewerOpen = true
        compose.runOnIdle { assertEquals(mapOf("row" to false, "viewer" to true), showing) }
        viewerOpen = false
        compose.runOnIdle { assertEquals(true, showing["row"]) }
        assertEquals(1, fake.surfaces.size)
    }
}
