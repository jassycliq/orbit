package com.jassycliq.orbit.checks

import org.jetbrains.kotlin.cli.common.ExitCode
import org.jetbrains.kotlin.cli.common.messages.CompilerMessageSeverity
import org.jetbrains.kotlin.cli.common.messages.CompilerMessageSourceLocation
import org.jetbrains.kotlin.cli.common.messages.MessageCollector
import org.jetbrains.kotlin.cli.jvm.K2JVMCompiler
import org.jetbrains.kotlin.config.Services
import java.io.File
import kotlin.io.path.createTempDirectory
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

    private class Result(val errorLines: List<Int>, val messages: String)

    private fun compile(code: String, disable: List<String> = emptyList()): Result {
        val dir = createTempDirectory("checks").toFile()
        val source = File(dir, "Test.kt").apply { writeText(PRELUDE + code.trimIndent()) }
        val errors = mutableListOf<Int>()
        val messages = StringBuilder()
        val collector = object : MessageCollector {
            override fun clear() = Unit
            override fun hasErrors() = errors.isNotEmpty()
            override fun report(severity: CompilerMessageSeverity, message: String, location: CompilerMessageSourceLocation?) {
                if (severity.isError) {
                    messages.appendLine("${location?.line}: $message")
                    errors += (location?.line ?: 0) - PRELUDE_LINES
                }
            }
        }
        val args = buildList {
            add(source.path)
            add("-d"); add(File(dir, "out").path)
            add("-classpath"); add(System.getProperty("java.class.path"))
            add("-no-stdlib"); add("-no-reflect")
            add("-Xplugin=" + pluginPath())
            disable.forEach { add("-P"); add("plugin:$PLUGIN_ID:disable=$it") }
        }
        val exit = K2JVMCompiler().exec(collector, Services.EMPTY, K2JVMCompiler().createArguments().also {
            K2JVMCompiler().parseArguments(args.toTypedArray(), it)
        })
        if (errors.isEmpty()) assertEquals(ExitCode.OK, exit, messages.toString())
        return Result(errors.sorted(), messages.toString())
    }

    /** The plugin's own classes and service files, as the build produced them for this test run. */
    private fun pluginPath(): String = System.getProperty("java.class.path").split(File.pathSeparator)
        .filter { "/compile-checks/checks-" in it && "/test" !in it }
        .joinToString(",")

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

        """.trimIndent() + "\n"
        val PRELUDE_LINES = PRELUDE.lines().size - 1
    }
}
