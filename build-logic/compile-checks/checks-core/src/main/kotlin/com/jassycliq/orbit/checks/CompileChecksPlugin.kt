package com.jassycliq.orbit.checks

import org.jetbrains.kotlin.compiler.plugin.AbstractCliOption
import org.jetbrains.kotlin.compiler.plugin.CliOption
import org.jetbrains.kotlin.compiler.plugin.CommandLineProcessor
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.CompilerConfigurationKey
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrar
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrarAdapter
import java.util.ServiceLoader

const val PLUGIN_ID = "com.jassycliq.orbit.compile-checks"

/** Names of rules turned off for this compilation (`-P plugin:<id>:disable=<name>`, repeatable). */
internal val DISABLED_CHECKS = CompilerConfigurationKey.create<List<String>>("disabled orbit compile checks")

/** Set for test compilations (`-P plugin:<id>:tests=true`), so rules with [CompileCheck.checksTests] off sit out. */
internal val TEST_SOURCES = CompilerConfigurationKey.create<Boolean>("orbit compile checks: test sources")

class CompileChecksCommandLineProcessor : CommandLineProcessor {
    override val pluginId = PLUGIN_ID
    override val pluginOptions = listOf(
        CliOption("disable", "<rule name>", "Turns a compile check off", required = false, allowMultipleOccurrences = true),
        CliOption("tests", "true|false", "Whether this compilation holds test sources", required = false),
    )

    override fun processOption(option: AbstractCliOption, value: String, configuration: CompilerConfiguration) {
        when (option.optionName) {
            "disable" -> configuration.appendList(DISABLED_CHECKS, value)
            "tests" -> configuration.put(TEST_SOURCES, value.toBoolean())
        }
    }
}

class CompileChecksRegistrar : CompilerPluginRegistrar() {
    override val pluginId = PLUGIN_ID
    override val supportsK2 = true

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        val loaded = ServiceLoader.load(CompileCheckSet::class.java, CompileCheckSet::class.java.classLoader)
            .flatMap { it.checks }
        val disabled = configuration.getList(DISABLED_CHECKS).toSet()
        val unknown = disabled - loaded.map { it.name }.toSet()
        require(unknown.isEmpty()) { "Unknown or not loaded Orbit compile checks: $unknown" }
        val tests = configuration.get(TEST_SOURCES, false)
        val checks = loaded.filter { it.name !in disabled && (it.checksTests || !tests) }
        if (checks.isEmpty()) return
        FirExtensionRegistrarAdapter.registerExtension(ChecksFirRegistrar(checks))
    }
}

private class ChecksFirRegistrar(private val checks: List<CompileCheck>) : FirExtensionRegistrar() {
    override fun ExtensionRegistrarContext.configurePlugin() {
        for (check in checks) {
            registerDiagnosticContainers(check.diagnostics)
            +{ session: org.jetbrains.kotlin.fir.FirSession -> CompileCheckExtension(session, check) }
        }
    }
}
