package com.jassycliq.orbit.checks.designsystem

import com.jassycliq.orbit.checks.CheckHarness
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RawDesignSystemImportsTest {
    @Test
    fun `raw buttons and clickables fail`() {
        val result = compile(
            """
            import androidx.compose.material3.Button
            import androidx.compose.material3.TextButton
            import androidx.compose.material3.IconButton
            import androidx.compose.material3.ExtendedFloatingActionButton
            import androidx.compose.foundation.clickable
            import androidx.compose.foundation.combinedClickable as tap
            """,
        )
        assertEquals((1..6).toList(), result.errorLines, result.messages)
        assertTrue("use OrbitButton" in result.messages, result.messages)
        assertTrue("wrapper's own import" in result.messages, result.messages)
        assertTrue("use throttledCombinedClickable" in result.messages, result.messages)
    }

    @Test
    fun `lookalikes, raw-on-purpose APIs and wrapper imports pass`() {
        val result = compile(
            """
            import androidx.compose.material3.ButtonDefaults
            import androidx.compose.material3.ButtonColors
            import androidx.compose.material3.IconButtonDefaults
            import androidx.compose.foundation.clickableWithSomething
            import androidx.compose.material3.MaterialTheme
            import androidx.compose.material3.Text
            import androidx.compose.material3.Icon
            import androidx.compose.material3.Surface
            import androidx.compose.material3.SnackbarHostState
            import androidx.compose.material3.Button // ds-wrapper
            // ds-wrapper: the wrapper itself
            import androidx.compose.material3.TextButton
            """,
        )
        assertEquals(emptyList(), result.errorLines, result.messages)
    }

    @Test
    fun `wrapped components and star imports fail`() {
        val result = compile(
            """
            import androidx.compose.material3.Scaffold
            import androidx.compose.material3.OutlinedTextField
            import androidx.compose.material3.ListItem
            import androidx.compose.material3.pulltorefresh.PullToRefreshBox
            import androidx.compose.material3.*
            import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
            """,
        )
        assertEquals((1..6).toList(), result.errorLines, result.messages)
        assertTrue("use OrbitPullToRefresh" in result.messages, result.messages)
        assertTrue("use explicit imports" in result.messages, result.messages)
    }

    @Test
    fun `tests are not checked and modules can opt out`() {
        val code = "import androidx.compose.material3.Button"
        assertEquals(emptyList(), compile(code, tests = true).errorLines)
        assertEquals(emptyList(), compile(code, disable = listOf("design-system-imports")).errorLines)
    }

    private fun compile(code: String, tests: Boolean = false, disable: List<String> = emptyList()) =
        CheckHarness.compile(code, tests = tests, disable = disable)
}
