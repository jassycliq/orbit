package com.jassycliq.orbit.checks

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OneLineSlotLambdaTest {
    @Test
    fun `one-line slot lambda in trailing position fails`() {
        val result = compile(
            """
            @Composable fun Screen(label: String) {
                Button(onClick = {}) { Text(label) }
                Button(onClick = {}) {
                    Text(label)
                }
            }
            """,
        )
        assertEquals(listOf(2, 3), result.errorLines, result.messages)
        assertTrue("content = { ... }" in result.messages, result.messages)
    }

    @Test
    fun `named slots, blocks and non-UI lambdas pass`() {
        val result = compile(
            """
            @Composable fun Screen(label: String, items: List<String>) {
                Button(onClick = {}, content = { Text(label) })
                Button(onClick = {}) {
                    Text(label)
                    Text(label)
                }
                Button(onClick = {}) {
                    Text(
                        label,
                    )
                }
                Button(onClick = {}) { }
                Effect(label) { println(label) }
                val upper = items.map { it.uppercase() }
                val size = remember { upper.size }
                label.let { Text(it) }
            }
            """,
        )
        assertEquals(emptyList(), result.errorLines, result.messages)
    }

    @Test
    fun `nullable slot, receiver slot and suppression`() {
        val result = compile(
            """
            @Composable fun Screen(label: String) {
                Card { Text(label) }
                Lazy { item { Text(label) } }
                @Suppress("ORBIT_ONE_LINE_TRAILING_LAMBDA")
                Card { Text(label) }
            }
            """,
        )
        assertEquals(listOf(2, 3), result.errorLines, result.messages)
    }

    @Test
    fun `a module can turn the rule off`() {
        val result = compile("@Composable fun Screen() { Card { Text(\"x\") } }", disable = listOf(OneLineSlotLambdaName))
        assertEquals(emptyList(), result.errorLines, result.messages)
    }

    private fun compile(code: String, disable: List<String> = emptyList()) =
        CheckHarness.compile(code, header = PRELUDE, disable = disable)

    private companion object {
        const val OneLineSlotLambdaName = "one-line-slot-lambda"
        val PRELUDE = """
            package test
            import androidx.compose.runtime.Composable
            @Composable fun Text(text: String) {}
            @Composable fun Button(onClick: () -> Unit, content: @Composable () -> Unit) {}
            @Composable fun Card(content: (@Composable () -> Unit)? = null) {}
            class LazyScope { fun item(content: @Composable () -> Unit) {} }
            @Composable fun Lazy(content: LazyScope.() -> Unit) {}
            @Composable fun Effect(key: Any?, block: suspend () -> Unit) {}
            @Composable fun <T> remember(calculation: () -> T): T = calculation()

        """
    }
}
