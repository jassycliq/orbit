package com.jassycliq.orbit.buildlogic

import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.gradle.api.provider.SetProperty
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilerPluginSupportPlugin
import org.jetbrains.kotlin.gradle.plugin.SubpluginArtifact
import org.jetbrains.kotlin.gradle.plugin.SubpluginOption

/** `orbitChecks { disable("one-line-slot-lambda") }` turns a compile check off for one module. */
abstract class CompileChecksExtension {
    abstract val disabled: SetProperty<String>

    fun disable(vararg rules: String) = disabled.addAll(*rules)
}

/**
 * Adds the repo's compile-time checks (the Kotlin compiler plugin in build-logic/compile-checks) to every Kotlin
 * compilation of the module, so breaking a rule fails `compileKotlin*` in the IDE and in CI alike. The plugin's
 * jar comes from the included build by project substitution; rules live in that build's `rules/` package.
 */
class CompileChecksGradlePlugin : KotlinCompilerPluginSupportPlugin {
    override fun apply(target: Project) {
        target.extensions.create("orbitChecks", CompileChecksExtension::class.java)
    }

    override fun isApplicable(kotlinCompilation: KotlinCompilation<*>) = true

    override fun getCompilerPluginId() = "com.jassycliq.orbit.compile-checks"

    override fun getPluginArtifact() = SubpluginArtifact(
        groupId = "com.jassycliq.orbit.buildlogic",
        artifactId = "compile-checks",
    )

    override fun applyToCompilation(kotlinCompilation: KotlinCompilation<*>): Provider<List<SubpluginOption>> {
        val project = kotlinCompilation.project
        val extension = project.extensions.getByType(CompileChecksExtension::class.java)
        return extension.disabled.map { rules -> rules.sorted().map { SubpluginOption("disable", it) } }
    }
}
