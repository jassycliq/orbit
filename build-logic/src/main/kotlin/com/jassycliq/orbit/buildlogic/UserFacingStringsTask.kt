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

/** Fails when main Kotlin sources hard-code user-facing text; see [UserFacingStrings] for what counts. */
@CacheableTask
abstract class CheckUserFacingStringsTask : DefaultTask() {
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
            UserFacingStrings.scan(file.readText()).map { "${file.relativeTo(root).path}:$it" }
        }
        report.get().asFile.apply { parentFile.mkdirs() }.writeText(problems.joinToString("\n"))
        if (problems.isNotEmpty()) {
            throw GradleException(
                "Hard-coded user-facing text (move it to src/commonMain/composeResources/values/strings.xml, " +
                    "or mark a line that isn't UI text with // ${UserFacingStrings.MARKER}):\n" +
                    problems.joinToString("\n") { "  $it" },
            )
        }
    }
}
