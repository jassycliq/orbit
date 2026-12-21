package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.screenSnapshot
import org.junit.Test

/** The connected choice group: rounded outer ends only, soft-S separators, selected fill at each position. */
class ChoiceGroupScreenshots : ScreenshotTest() {
    private val options = listOf("Always", "Wi-Fi only", "Never")

    @Test
    fun choiceGroups() = screenSnapshot("choice_group", content = { ChoiceGroups() })

    @Test
    fun choiceGroupsDark() = screenSnapshot("choice_group_dark", dark = true, content = { ChoiceGroups() })

    @Composable
    private fun ChoiceGroups() {
        Column(Modifier.padding(Dimens.pagePadding), verticalArrangement = Arrangement.spacedBy(Dimens.space16)) {
            options.forEach { selected ->
                OrbitChoiceGroup(options = options, selected = selected, label = { it }, onSelect = {})
            }
            OrbitChoiceGroup(options = listOf("Large", "Compact"), selected = "Compact", label = { it }, onSelect = {})
            OrbitChoiceGroup(options = listOf("Write", "Preview"), selected = "Write", label = { it }, onSelect = {}, fillWidth = false)
            OrbitChoiceGroup(options = options, selected = "Never", label = { it }, onSelect = {}, enabled = false)
            // More than four options: straight separators.
            OrbitChoiceGroup(options = listOf("1", "2", "3", "4", "5"), selected = "3", label = { it }, onSelect = {})
        }
    }
}
