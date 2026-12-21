import com.jassycliq.orbit.buildlogic.GenerateDesignTokensTask
import com.jassycliq.orbit.buildlogic.UpdateDesignMdTask
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

// Generates Compose constants from design/orbit.tokens.json (W3C DTCG) into commonMain, after linting the
// tokens (references, orphans, WCAG contrast) and checking design/DESIGN.md is in sync. Apply after
// orbit.compose.
val tokensJson = isolated.rootProject.projectDirectory.file("design/orbit.tokens.json")
val designMdSource = isolated.rootProject.projectDirectory.file("design/DESIGN.md")

val generateDesignTokens = tasks.register<GenerateDesignTokensTask>("generateDesignTokens") {
    group = "design system"
    description = "Lints design/orbit.tokens.json and DESIGN.md, then generates OrbitTokens.kt."
    tokenFile.set(tokensJson)
    designMd.set(designMdSource)
    packageName.set("com.jassycliq.orbit.core.designsystem.tokens")
    outputDir.set(layout.buildDirectory.dir("generated/designTokens/commonMain/kotlin"))
}

tasks.register<UpdateDesignMdTask>("updateDesignMd") {
    group = "design system"
    description = "Regenerates the token block of design/DESIGN.md's front matter."
    tokenFile.set(tokensJson)
    designMd.set(designMdSource)
}

extensions.configure<KotlinMultiplatformExtension> {
    sourceSets.getByName("commonMain").kotlin.srcDir(generateDesignTokens.map { it.outputDir })
}

// The linter's own tests live in build-logic; hang them on this module's unit tests so `./gradlew jvmTest`
// (and CI) runs them.
tasks.matching { it.name == "jvmTest" }.configureEach {
    dependsOn(gradle.includedBuild("build-logic").task(":test"))
}
