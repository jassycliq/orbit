package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.screenshots.OrbitSurface
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.goldenPath
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Every button idle and loading, caught mid-sweep: the label stays, light crosses it, and nothing changes size. */
class LoadingButtonScreenshots : ScreenshotTest() {
    @get:Rule
    val compose = createComposeRule()

    private val loading = mutableStateOf(false)
    private var clicks = 0

    @Test
    fun loadingButtons() = golden("loading_buttons", dark = false)

    @Test
    fun loadingButtonsDark() = golden("loading_buttons_dark", dark = true)

    @Test
    fun loadingKeepsTheSizeAndIgnoresTaps() {
        start(dark = false)
        val idle = TAGS.map { compose.onNodeWithTag(it).fetchSemanticsNode().size }
        load()
        assertEquals(idle, TAGS.map { compose.onNodeWithTag(it).fetchSemanticsNode().size })
        TAGS.forEach { tag ->
            compose.onNodeWithTag(tag).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Loading")) // not-ui-text: what TalkBack reads
            compose.onNodeWithTag(tag).performClick()
        }
        assertEquals(0, clicks)
    }

    private fun golden(name: String, dark: Boolean) {
        start(dark)
        load()
        compose.onRoot().captureRoboImage(goldenPath(name))
    }

    private fun start(dark: Boolean) {
        compose.mainClock.autoAdvance = false
        compose.setContent(composable = { OrbitSurface(dark, pureBlack = false, content = { Buttons() }) })
        compose.mainClock.advanceTimeByFrame()
    }

    private fun load() {
        compose.runOnUiThread {
            loading.value = true
            Snapshot.sendApplyNotifications()
        }
        compose.mainClock.advanceTimeBy(MID_SWEEP_MS)
    }

    @Composable
    private fun Buttons() {
        Row(Modifier.padding(Dimens.pagePadding), horizontalArrangement = Arrangement.spacedBy(Dimens.space16)) {
            Kinds(loading = false, onClick = {}, tag = { Modifier })
            Kinds(loading = loading.value, onClick = { clicks++ }, tag = { Modifier.testTag(it) })
        }
    }

    @Composable
    private fun Kinds(loading: Boolean, onClick: () -> Unit, tag: (String) -> Modifier) {
        Column(Modifier.width(160.dp), Arrangement.spacedBy(Dimens.space8), Alignment.CenterHorizontally) {
            val star = @Composable { Icon(Icons.Filled.Star, contentDescription = null) }
            OrbitButton(onClick, tag("filled"), loading = loading, content = { Text("Post") })
            OrbitFilledTonalButton(onClick, tag("tonal"), loading = loading, content = { Text("Join") })
            OrbitOutlinedButton(onClick, tag("outlined"), loading = loading, content = { Text("Joined") })
            OrbitTextButton(onClick, tag("text"), loading = loading, content = { Text("Load more comments") })
            OrbitIconButton(onClick, tag("icon"), loading = loading, content = star)
            OrbitFilledTonalIconButton(onClick, tag("tonalIcon"), loading = loading, content = star)
            OrbitGlassIconButton(onClick, OrbitGlass.Dark, tag("glass"), loading = loading, content = star)
            OrbitExtendedFab(
                onClick = onClick,
                icon = { Icon(Icons.Filled.Check, contentDescription = null) },
                text = { Text("Save") },
                modifier = tag("fab"),
                loading = loading,
            )
        }
    }

    private companion object {
        const val MID_SWEEP_MS = 600L
        val TAGS = listOf("filled", "tonal", "outlined", "text", "icon", "tonalIcon", "glass", "fab")
    }
}
