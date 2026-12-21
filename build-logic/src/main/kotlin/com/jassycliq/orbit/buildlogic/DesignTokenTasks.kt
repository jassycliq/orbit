package com.jassycliq.orbit.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/** Lints the DTCG token file and DESIGN.md, then generates `OrbitTokens.kt`. Any lint problem fails the build. */
@CacheableTask
abstract class GenerateDesignTokensTask : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val tokenFile: RegularFileProperty

    @get:InputFile @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val designMd: RegularFileProperty

    @get:Input
    abstract val packageName: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val tokens = loadAndLint(tokenFile.get().asFile)
        val md = designMd.get().asFile
        val text = md.readText()
        val synced = tokens.syncDesignMd(text)
        if (synced != text) {
            throw GradleException(
                "${md.name} is out of date with ${tokenFile.get().asFile.name}. " +
                    "Run ./gradlew :core:designsystem:updateDesignMd and commit the result.",
            )
        }
        val dir = outputDir.get().asFile.apply { deleteRecursively() }
        val file = dir.resolve(packageName.get().replace('.', '/')).resolve("OrbitTokens.kt")
        file.parentFile.mkdirs()
        file.writeText(tokens.kotlinSource(packageName.get()))
    }
}

/** Rewrites the generated part of DESIGN.md's front matter from the token file. */
@DisableCachingByDefault(because = "Edits a source file in place")
abstract class UpdateDesignMdTask : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val tokenFile: RegularFileProperty

    @get:org.gradle.api.tasks.Internal
    abstract val designMd: RegularFileProperty

    @TaskAction
    fun update() {
        val tokens = loadAndLint(tokenFile.get().asFile)
        val md = designMd.get().asFile
        md.writeText(tokens.syncDesignMd(md.readText()))
    }
}

private fun loadAndLint(file: java.io.File): DesignTokens {
    val tokens = try {
        DesignTokens.parse(file)
    } catch (e: DesignTokens.TokenError) {
        throw GradleException("${file.name}: ${e.message}")
    }
    val problems = tokens.lint()
    if (problems.isNotEmpty()) {
        throw GradleException("${file.name} failed design-token lint:\n" + problems.joinToString("\n") { "  - $it" })
    }
    return tokens
}
