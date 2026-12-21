package com.jassycliq.orbit.checks

import org.jetbrains.kotlin.diagnostics.KtDiagnosticsContainer
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.DeclarationCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.expression.ExpressionCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.type.TypeCheckers
import org.jetbrains.kotlin.fir.analysis.extensions.FirAdditionalCheckersExtension

/**
 * One repo rule enforced at compile time. A rule is a set of FIR checkers (they see resolved calls and types,
 * so rules can be exact where a text scan has to guess) plus the diagnostics they report.
 *
 * Rules live in rule-set modules (`checks-compose`, ...), never in this core. To add one: implement it in the
 * rule set that fits (or a new module), report with an `error…` factory declared in [diagnostics], and list it
 * in that module's [CompileCheckSet]. A Gradle module can turn a rule off with `orbitChecks { disable("<name>") }`,
 * and a single site with `@Suppress("<DIAGNOSTIC_NAME>")`.
 */
interface CompileCheck {
    /** Stable kebab-case name, used to turn the rule off. */
    val name: String

    /** The diagnostics this rule reports (each needs a message in the container's renderer map). */
    val diagnostics: KtDiagnosticsContainer

    /**
     * False for rules about shipped code only (UI text, ...): test compilations then skip the rule. The Gradle
     * plugin tells the compiler which compilations are tests.
     */
    val checksTests: Boolean get() = true

    val expressionCheckers: ExpressionCheckers? get() = null
    val declarationCheckers: DeclarationCheckers? get() = null
    val typeCheckers: TypeCheckers? get() = null
}

/**
 * A rule-set module's entry point, found with [java.util.ServiceLoader]: the module lists its implementation in
 * `META-INF/services/com.jassycliq.orbit.checks.CompileCheckSet`. A rule set runs in a compilation only when
 * its jar is on the compiler plugin classpath, which the Gradle conventions decide per module.
 */
interface CompileCheckSet {
    val checks: List<CompileCheck>
}

/** Puts one [CompileCheck]'s checkers into a FIR session. */
internal class CompileCheckExtension(session: FirSession, private val check: CompileCheck) :
    FirAdditionalCheckersExtension(session) {
    override val expressionCheckers: ExpressionCheckers get() = check.expressionCheckers ?: super.expressionCheckers
    override val declarationCheckers: DeclarationCheckers get() = check.declarationCheckers ?: super.declarationCheckers
    override val typeCheckers: TypeCheckers get() = check.typeCheckers ?: super.typeCheckers
}
