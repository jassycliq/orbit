package com.jassycliq.orbit.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** Fails when main Kotlin sources import a raw component that has a design-system wrapper; see [DesignSystemImports]. */
@CacheableTask
abstract class CheckDesignSystemImportsTask : DefaultTask() {
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:Internal
    abstract val projectDir: DirectoryProperty

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val root = projectDir.get().asFile
        val problems = sources.files.filter { it.extension == "kt" }.sortedBy { it.path }.flatMap { file ->
            DesignSystemImports.scan(file.readText()).map { "${file.relativeTo(root).path}:$it" }
        }
        report.get().asFile.apply { parentFile.mkdirs() }.writeText(problems.joinToString("\n"))
        if (problems.isNotEmpty()) {
            throw GradleException(
                "Raw components that have a :core:designsystem wrapper (the wrapper adds throttleFirst, loading " +
                    "states, ...). Use the wrapper, or mark a wrapper's own import with // ${DesignSystemImports.MARKER}:\n" +
                    problems.joinToString("\n") { "  $it" },
            )
        }
    }
}
