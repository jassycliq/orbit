package com.jassycliq.orbit.core.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.resources.Res
import com.jassycliq.orbit.core.designsystem.resources.orbit_app_icon
import com.jassycliq.orbit.core.designsystem.resources.orbit_mascot
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import org.jetbrains.compose.resources.painterResource
import org.junit.Test

/** Orbit's vector mascot and round app icon, at a large size and at launcher-icon sizes, in both themes. */
class BrandScreenshots : ScreenshotTest() {
    @Test
    fun light() = snapshot("brand_mascot_and_icon", content = { Brand() })

    @Test
    fun dark() = snapshot("brand_mascot_and_icon_dark", dark = true, content = { Brand() })
}

@Composable
private fun Brand() {
    Row(
        modifier = Modifier.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(Res.drawable.orbit_mascot), contentDescription = null, modifier = Modifier.size(width = 200.dp, height = 233.dp))
        Image(painterResource(Res.drawable.orbit_app_icon), contentDescription = null, modifier = Modifier.size(96.dp))
        Image(painterResource(Res.drawable.orbit_app_icon), contentDescription = null, modifier = Modifier.size(48.dp))
    }
}
