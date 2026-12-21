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
 * To add a rule: implement this in `rules/`, report with an `error…` factory declared in [diagnostics], and
 * list it in [CompileChecks.all]. A module can turn a rule off with `orbitChecks { disable("<name>") }`,
 * and a single site with `@Suppress("<DIAGNOSTIC_NAME>")`.
 */
interface CompileCheck {
    /** Stable kebab-case name, used to turn the rule off. */
    val name: String

    /** The diagnostics this rule reports (each needs a message in the container's renderer map). */
    val diagnostics: KtDiagnosticsContainer

    val expressionCheckers: ExpressionCheckers? get() = null
    val declarationCheckers: DeclarationCheckers? get() = null
    val typeCheckers: TypeCheckers? get() = null
}

/** Puts one [CompileCheck]'s checkers into a FIR session. */
internal class CompileCheckExtension(session: FirSession, private val check: CompileCheck) :
    FirAdditionalCheckersExtension(session) {
    override val expressionCheckers: ExpressionCheckers get() = check.expressionCheckers ?: super.expressionCheckers
    override val declarationCheckers: DeclarationCheckers get() = check.declarationCheckers ?: super.declarationCheckers
    override val typeCheckers: TypeCheckers get() = check.typeCheckers ?: super.typeCheckers
}
