package com.jassycliq.orbit.buildlogic

/**
 * Keeps coroutine plumbing in `:core:coroutines`: scopes, dispatchers and the exception handler come from DI,
 * so code elsewhere doesn't build its own scopes or hand-roll the try/catch-CancellationException dance.
 *
 * Flags, in main sources outside `:core:coroutines`:
 * - `CoroutineScope(...)`, `MainScope()`, `GlobalScope`, `SupervisorJob()`: inject `PresenterScopes` or the
 *   `@AppCoroutineScope` scope instead.
 * - `Dispatchers.*`: inject `OrbitDispatchers` (or read `LocalOrbitDispatchers` in a composable).
 * - `rememberCoroutineScope()` in a presenter: use `PresenterScopes.rememberScope`. UI code may still use it
 *   for animations, which need the composition's frame clock.
 * - `catch (... CancellationException)`: let the scope's handler take the failure, or pass `onError`.
 * A line that really needs one takes a `// coroutines-ok: <why>` comment at its end or on the line above.
 */
object CoroutineRules {
    const val MARKER = "coroutines-ok"

    data class Finding(val line: Int, val message: String) {
        override fun toString() = "$line: $message"
    }

    private class Rule(val pattern: Regex, val message: String, val presentersOnly: Boolean = false)

    private val rules = listOf(
        Rule(Regex("""(?<![\w.])(CoroutineScope|MainScope)\("""), "builds its own CoroutineScope; inject PresenterScopes or @AppCoroutineScope"),
        Rule(Regex("""\bGlobalScope\b"""), "uses GlobalScope; inject @AppCoroutineScope"),
        Rule(Regex("""\bSupervisorJob\("""), "builds its own Job; inject PresenterScopes or @AppCoroutineScope"),
        Rule(Regex("""\bDispatchers\.(Main|IO|Default|Unconfined)\b"""), "reads Dispatchers directly; inject OrbitDispatchers or use LocalOrbitDispatchers"),
        Rule(Regex("""\brememberCoroutineScope\("""), "presenter uses rememberCoroutineScope(); use PresenterScopes.rememberScope", presentersOnly = true),
        Rule(Regex("""catch\s*\([^)]*CancellationException"""), "hand-rolled coroutine try/catch; pass onError to launch/LaunchedEffect or let the scope's handler report it"),
    )

    fun scan(fileName: String, source: String): List<Finding> {
        val presenter = fileName.endsWith("Presenter.kt")
        val lines = source.lines()
        val findings = mutableListOf<Finding>()
        lines.forEachIndexed { index, raw ->
            val code = raw.substringBefore("//").trim()
            if (code.isEmpty() || code.startsWith("*") || code.startsWith("/*") || code.startsWith("import ")) return@forEachIndexed
            val above = lines.getOrElse(index - 1) { "" }.trimStart()
            if (MARKER in raw || above.startsWith("//") && MARKER in above) return@forEachIndexed
            for (rule in rules) {
                if (rule.presentersOnly && !presenter) continue
                if (rule.pattern.containsMatchIn(code)) findings += Finding(index + 1, rule.message)
            }
        }
        return findings
    }
}
