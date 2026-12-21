import com.jassycliq.orbit.buildlogic.ModuleGraph

// Applied to every project from the root build script, so a module that skips the convention plugins is
// checked too. Fails at configuration time with the offending edge; the rules are in ModuleGraph.
val owner = path
configurations.configureEach {
    // commonTestImplementation, jvmTestImplementation, androidHostTestImplementation, testImplementation, ...
    val forTests = name.startsWith("test") || name.contains("Test")
    dependencies.withType<ProjectDependency>().configureEach {
        ModuleGraph.violation(owner, this.path, forTests)?.let { throw GradleException(it) }
    }
}
