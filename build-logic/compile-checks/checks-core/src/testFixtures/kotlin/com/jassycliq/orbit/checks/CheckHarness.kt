package com.jassycliq.orbit.checks

import org.jetbrains.kotlin.cli.common.ExitCode
import org.jetbrains.kotlin.cli.common.messages.CompilerMessageSeverity
import org.jetbrains.kotlin.cli.common.messages.CompilerMessageSourceLocation
import org.jetbrains.kotlin.cli.common.messages.MessageCollector
import org.jetbrains.kotlin.cli.jvm.K2JVMCompiler
import org.jetbrains.kotlin.config.Services
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.assertEquals

/**
 * Compiles a snippet with the real Kotlin compiler, the core plugin and the rule sets on the test classpath, and
 * returns the error lines. Rule-set tests use it (`testImplementation(testFixtures(project(":checks-core")))`);
 * stand-ins for library APIs (Compose, Material) go in the rule set's test sources, which are on the classpath.
 */
object CheckHarness {
    class Result(val errorLines: List<Int>, val messages: String)

    /**
     * @param header lines put before [code] (package, imports, stubs); reported lines count from [code]'s first.
     * @param fileName the snippet's file name, for rules that look at it.
     * @param tests compile as a test compilation.
     * @param facts module facts as `key=value` (see ModuleFacts), as the Gradle plugin passes them.
     */
    fun compile(
        code: String,
        header: String = "",
        fileName: String = "Test.kt",
        disable: List<String> = emptyList(),
        tests: Boolean = false,
        facts: List<String> = emptyList(),
    ): Result {
        val dir = createTempDirectory("checks").toFile()
        val prelude = header.trimIndent().let { if (it.isEmpty()) "" else it + "\n" }
        val headerLines = prelude.count { it == '\n' }
        val source = File(dir, fileName).apply { writeText(prelude + code.trimIndent()) }
        val errors = mutableListOf<Int>()
        val messages = StringBuilder()
        val collector = object : MessageCollector {
            override fun clear() = Unit
            override fun hasErrors() = errors.isNotEmpty()
            override fun report(severity: CompilerMessageSeverity, message: String, location: CompilerMessageSourceLocation?) {
                if (severity.isError) {
                    messages.appendLine("${location?.line}: $message")
                    errors += (location?.line ?: 0) - headerLines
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
            if (tests) { add("-P"); add("plugin:$PLUGIN_ID:tests=true") }
            facts.forEach { add("-P"); add("plugin:$PLUGIN_ID:fact=$it") }
        }
        val exit = K2JVMCompiler().exec(collector, Services.EMPTY, K2JVMCompiler().createArguments().also {
            K2JVMCompiler().parseArguments(args.toTypedArray(), it)
        })
        if (errors.isEmpty()) assertEquals(ExitCode.OK, exit, messages.toString())
        return Result(errors.sorted(), messages.toString())
    }

    /** The plugin's own classes and service files, as the build produced them for this test run. */
    private fun pluginPath(): String = System.getProperty("java.class.path").split(File.pathSeparator)
        .filter { "/compile-checks/checks-" in it && "/test" !in it && "test-fixtures" !in it && "testFixtures" !in it }
        .joinToString(",")
}
