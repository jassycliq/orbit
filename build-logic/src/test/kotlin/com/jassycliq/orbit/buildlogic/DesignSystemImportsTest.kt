package com.jassycliq.orbit.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesignSystemImportsTest {
    @Test
    fun flagsRawButtonsAndClickables() {
        val source = """
            import androidx.compose.material3.Button
            import androidx.compose.material3.TextButton
            import androidx.compose.material3.IconButton
            import androidx.compose.material3.ExtendedFloatingActionButton
            import androidx.compose.foundation.clickable
            import androidx.compose.foundation.combinedClickable as tap
        """.trimIndent()
        assertEquals(
            listOf("OrbitButton", "OrbitTextButton", "OrbitIconButton", "OrbitExtendedFab", "throttledClickable", "throttledCombinedClickable"),
            DesignSystemImports.scan(source).map { it.replacement },
        )
        assertEquals(listOf(1, 2, 3, 4, 5, 6), DesignSystemImports.scan(source).map { it.line })
    }

    @Test
    fun ignoresLookalikesAndWrapperImports() {
        val source = """
            import androidx.compose.material3.ButtonDefaults
            import androidx.compose.material3.ButtonColors
            import androidx.compose.material3.IconButtonDefaults
            import androidx.compose.material3.ToggleButton
            import androidx.compose.foundation.clickableWithSomething
            import androidx.compose.material3.Button // ds-wrapper
            import com.jassycliq.orbit.core.designsystem.components.OrbitButton
        """.trimIndent()
        assertTrue(DesignSystemImports.scan(source).isEmpty())
    }

    @Test
    fun takesAnExtendedList() {
        val banned = DesignSystemImports.BANNED + ("androidx.compose.material3.Card" to "OrbitCard")
        assertEquals(listOf("OrbitCard"), DesignSystemImports.scan("import androidx.compose.material3.Card", banned).map { it.replacement })
    }
}
