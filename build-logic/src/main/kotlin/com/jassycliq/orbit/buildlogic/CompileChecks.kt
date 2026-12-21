package com.jassycliq.orbit.buildlogic

import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.gradle.api.provider.SetProperty
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilerPluginSupportPlugin
import org.jetbrains.kotlin.gradle.plugin.SubpluginArtifact
import org.jetbrains.kotlin.gradle.plugin.SubpluginOption

/**
 * `orbitChecks { ... }`: which rule sets run in this module and which rules are off.
 * Conventions add rule sets (orbit.compose adds "compose"); a module rarely needs to touch this itself.
 */
abstract class CompileChecksExtension {
    /** Rule-set modules of build-logic/compile-checks to load, by suffix: "compose" -> checks-compose. */
    abstract val ruleSets: SetProperty<String>

    /** Rule names turned off in this module. */
    abstract val disabled: SetProperty<String>

    fun ruleSet(vararg names: String) = ruleSets.addAll(*names)

    fun disable(vararg rules: String) = disabled.addAll(*rules)
}

/**
 * Adds the repo's compile-time checks (the Kotlin compiler plugin in build-logic/compile-checks) to every Kotlin
 * compilation of the module, so breaking a rule fails `compileKotlin*` in the IDE and in CI alike. The core jar
 * holds no rules; each rule set in [CompileChecksExtension.ruleSets] goes on the compiler plugin classpath next
 * to it. Jars come from the included build by project substitution.
 */
class CompileChecksGradlePlugin : KotlinCompilerPluginSupportPlugin {
    override fun apply(target: Project) {
        val extension = target.extensions.create("orbitChecks", CompileChecksExtension::class.java)
        // Rule-set jars join the core on every compilation's compiler plugin classpath.
        target.configurations.matching { it.name.startsWith(PLUGIN_CLASSPATH) }.configureEach {
            dependencies.addAllLater(
                extension.ruleSets.map { sets -> sets.sorted().map { target.dependencies.create("$GROUP:checks-$it") } },
            )
        }
    }

    override fun isApplicable(kotlinCompilation: KotlinCompilation<*>) = true

    override fun getCompilerPluginId() = "com.jassycliq.orbit.compile-checks"

    override fun getPluginArtifact() = SubpluginArtifact(groupId = GROUP, artifactId = "checks-core")

    override fun applyToCompilation(kotlinCompilation: KotlinCompilation<*>): Provider<List<SubpluginOption>> {
        val extension = kotlinCompilation.project.extensions.getByType(CompileChecksExtension::class.java)
        // Rules about shipped code (UI text, coroutine scopes, design-system imports) sit out test compilations
        // (jvm "test", Android "hostTest"/"unitTest"/"androidTest", ...).
        val tests = kotlinCompilation.name.contains("test", ignoreCase = true)
        val project = kotlinCompilation.project
        // The permissions rule set checks each Permission a module uses against the module's own manifest.
        val manifest = project.providers.fileContents(project.layout.projectDirectory.file(ANDROID_MANIFEST)).asText.orElse("")
        return extension.disabled.zip(manifest) { rules, xml ->
            rules.sorted().map { SubpluginOption("disable", it) } +
                listOfNotNull(SubpluginOption("tests", "true").takeIf { tests }) +
                manifestPermissions(xml).map { SubpluginOption("fact", "manifest-permission=$it") }
        }
    }

    /** The `<uses-permission>` (and `-sdk-23`) names in an Android manifest. */
    internal fun manifestPermissions(xml: String): List<String> =
        USES_PERMISSION.findAll(xml.replace(XML_COMMENT, "")).map { it.groupValues[1] }.distinct().sorted().toList()

    private companion object {
        const val GROUP = "com.jassycliq.orbit.buildlogic"
        const val PLUGIN_CLASSPATH = "kotlinCompilerPluginClasspath"
        const val ANDROID_MANIFEST = "src/androidMain/AndroidManifest.xml"
        val XML_COMMENT = Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)
        val USES_PERMISSION = Regex("""<uses-permission(?:-sdk-23)?\b[^>]*?android:name\s*=\s*"([^"]+)"""")
    }
}
