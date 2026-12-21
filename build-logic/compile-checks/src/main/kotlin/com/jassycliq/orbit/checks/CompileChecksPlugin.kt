package com.jassycliq.orbit.checks

import org.jetbrains.kotlin.compiler.plugin.AbstractCliOption
import org.jetbrains.kotlin.compiler.plugin.CliOption
import org.jetbrains.kotlin.compiler.plugin.CommandLineProcessor
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.CompilerConfigurationKey
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrar
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrarAdapter

const val PLUGIN_ID = "com.jassycliq.orbit.compile-checks"

/** Names of rules turned off for this compilation (`-P plugin:<id>:disable=<name>`, repeatable). */
internal val DISABLED_CHECKS = CompilerConfigurationKey.create<List<String>>("disabled orbit compile checks")

class CompileChecksCommandLineProcessor : CommandLineProcessor {
    override val pluginId = PLUGIN_ID
    override val pluginOptions = listOf(
        CliOption("disable", "<rule name>", "Turns a compile check off", required = false, allowMultipleOccurrences = true),
    )

    override fun processOption(option: AbstractCliOption, value: String, configuration: CompilerConfiguration) {
        if (option.optionName == "disable") configuration.appendList(DISABLED_CHECKS, value)
    }
}

class CompileChecksRegistrar : CompilerPluginRegistrar() {
    override val pluginId = PLUGIN_ID
    override val supportsK2 = true

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        val disabled = configuration.getList(DISABLED_CHECKS).toSet()
        val unknown = disabled - CompileChecks.all.map { it.name }.toSet()
        require(unknown.isEmpty()) { "Unknown Orbit compile checks: $unknown" }
        val checks = CompileChecks.all.filter { it.name !in disabled }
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
