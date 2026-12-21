package com.jassycliq.orbit.checks.compose

import com.jassycliq.orbit.checks.CompileCheck
import org.jetbrains.kotlin.KtFakeSourceElementKind
import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.KtDiagnosticsContainer
import org.jetbrains.kotlin.diagnostics.error1
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.diagnostics.rendering.CommonRenderers
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.ExpressionCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.declarations.FirValueParameter
import org.jetbrains.kotlin.fir.expressions.FirAnonymousFunctionExpression
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.FirReturnExpression
import org.jetbrains.kotlin.fir.expressions.FirStatement
import org.jetbrains.kotlin.fir.expressions.resolvedArgumentMapping
import org.jetbrains.kotlin.fir.expressions.unwrapArgument
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.customAnnotations
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.types.lowerBoundIfFlexible
import org.jetbrains.kotlin.fir.declarations.toAnnotationClassId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

/**
 * Jose's rule: trailing-lambda syntax is for larger UI blocks; a one-liner goes in as a named argument.
 *
 * ```
 * OrbitButton(onClick = onSave) { Text(label) }          // error
 * OrbitButton(onClick = onSave, content = { Text(label) }) // ok
 * OrbitButton(onClick = onSave) {                           // ok: a block
 *     Icon(Icons.Default.Check, contentDescription = null)
 *     Text(label)
 * }
 * ```
 *
 * Flagged: a trailing lambda that fills a `@Composable` function-type parameter (a UI slot: `content`,
 * `itemContent`, `title`, ...) and whose body is one statement written on one line. That statement may be
 * laid out on its own line inside braces; what counts is that the code itself is a one-liner.
 *
 * Not flagged, by design: lambdas for non-composable parameters (`launch {}`, `map {}`, `remember {}`,
 * `LaunchedEffect {}`, `let {}`, click handlers), empty lambdas, and slots whose body has several statements or
 * a statement spanning lines.
 */
object OneLineSlotLambda : CompileCheck {
    override val name = "one-line-slot-lambda"
    override val diagnostics = Diagnostics

    override val expressionCheckers = object : ExpressionCheckers() {
        override val functionCallCheckers: Set<FirFunctionCallChecker> = setOf(Checker)
    }

    object Diagnostics : KtDiagnosticsContainer() {
        /** Argument: the slot parameter's name. */
        val ORBIT_ONE_LINE_TRAILING_LAMBDA by error1<PsiElement, String>()

        override fun getRendererFactory(): BaseDiagnosticRendererFactory = Renderers
    }

    private object Renderers : BaseDiagnosticRendererFactory() {
        override val MAP by KtDiagnosticFactoryToRendererMap("OrbitCompileChecks") { map ->
            map.put(
                Diagnostics.ORBIT_ONE_LINE_TRAILING_LAMBDA,
                "One-line UI lambda in trailing position: pass it as a named argument instead ({0} = '{' ... '}'). " +
                    "Trailing lambdas are for multi-line UI blocks.",
                CommonRenderers.STRING,
            )
        }
    }

    private object Checker : FirFunctionCallChecker(MppCheckerKind.Common) {
        context(context: CheckerContext, reporter: DiagnosticReporter)
        override fun check(expression: FirFunctionCall) {
            val mapping = expression.resolvedArgumentMapping ?: return
            for ((argument, parameter) in mapping) {
                val lambda = argument.unwrapArgument() as? FirAnonymousFunctionExpression ?: continue
                if (!lambda.isTrailingLambda) continue
                if (!parameter.isComposableSlot(context.session)) continue
                if (!lambda.isOneLiner()) continue
                reporter.reportOn(lambda.source, Diagnostics.ORBIT_ONE_LINE_TRAILING_LAMBDA, parameter.name.asString())
            }
        }
    }

    private val composable = ClassId(FqName("androidx.compose.runtime"), Name.identifier("Composable"))
    private val composeInternal = FqName("androidx.compose.runtime.internal")

    /** True for `@Composable` function types; the Compose plugin turns them into `ComposableFunctionN` kinds. */
    private fun FirValueParameter.isComposableSlot(session: FirSession): Boolean {
        val type: ConeKotlinType = returnTypeRef.coneType.fullyExpandedType(session)
        if (type.customAnnotations.any { it.toAnnotationClassId(session) == composable }) return true
        val classId = (type.lowerBoundIfFlexible() as? ConeClassLikeType)?.lookupTag?.classId ?: return false
        return classId.packageFqName == composeInternal && classId.shortClassName.asString().startsWith("ComposableFunction")
    }

    private fun FirAnonymousFunctionExpression.isOneLiner(): Boolean {
        val statements = anonymousFunction.body?.statements.orEmpty().filterNot { it.isImplicitUnit() }
        val only = statements.singleOrNull() ?: return false
        val text = only.realSourceText() ?: return false
        return '\n' !in text.trim()
    }

    /** FIR closes a Unit lambda with a synthetic `return Unit`; it isn't code anyone wrote. */
    private fun FirStatement.isImplicitUnit(): Boolean =
        this is FirReturnExpression && source?.kind is KtFakeSourceElementKind && result.source?.kind is KtFakeSourceElementKind

    private fun FirStatement.realSourceText(): CharSequence? {
        val statement = if (this is FirReturnExpression && source?.kind is KtFakeSourceElementKind) result else this
        return statement.source?.text
    }
}
