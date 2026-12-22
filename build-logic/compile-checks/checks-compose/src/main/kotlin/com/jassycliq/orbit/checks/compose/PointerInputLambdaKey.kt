package com.jassycliq.orbit.checks.compose

import com.jassycliq.orbit.checks.CompileCheck
import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.KtDiagnosticsContainer
import org.jetbrains.kotlin.diagnostics.error0
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.ExpressionCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.FirVarargArgumentsExpression
import org.jetbrains.kotlin.fir.expressions.resolvedArgumentMapping
import org.jetbrains.kotlin.fir.expressions.unwrapArgument
import org.jetbrains.kotlin.fir.references.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.types.isSomeFunctionType
import org.jetbrains.kotlin.fir.types.resolvedType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

/**
 * A callback isn't a key for `Modifier.pointerInput`. It's usually a new instance each time its row is drawn again, and
 * a new key restarts the gesture: a tap whose row redraws between press and release is lost, a drag stops half way.
 *
 * ```
 * Modifier.pointerInput(onOpen) { detectTapGestures(onTap = { onOpen() }) } // error
 *
 * val currentOnOpen by rememberUpdatedState(onOpen)
 * Modifier.pointerInput(Unit) { detectTapGestures(onTap = { currentOnOpen() }) } // ok
 * ```
 */
object PointerInputLambdaKey : CompileCheck {
    override val name = "pointer-input-lambda-key"
    override val diagnostics = Diagnostics

    override val expressionCheckers = object : ExpressionCheckers() {
        override val functionCallCheckers: Set<FirFunctionCallChecker> = setOf(Checker)
    }

    object Diagnostics : KtDiagnosticsContainer() {
        val ORBIT_POINTER_INPUT_LAMBDA_KEY by error0<PsiElement>()

        override fun getRendererFactory(): BaseDiagnosticRendererFactory = Renderers
    }

    private object Renderers : BaseDiagnosticRendererFactory() {
        override val MAP by KtDiagnosticFactoryToRendererMap("OrbitCompileChecks") { map ->
            map.put(
                Diagnostics.ORBIT_POINTER_INPUT_LAMBDA_KEY,
                "A callback as a pointerInput key restarts the gesture whenever it's a new instance, which loses the tap or " +
                    "drag under way. Read it through rememberUpdatedState and leave it out of the keys.",
            )
        }
    }

    private object Checker : FirFunctionCallChecker(MppCheckerKind.Common) {
        context(context: CheckerContext, reporter: DiagnosticReporter)
        override fun check(expression: FirFunctionCall) {
            if (expression.calleeReference.toResolvedCallableSymbol()?.callableId != pointerInput) return
            val mapping = expression.resolvedArgumentMapping ?: return
            for ((argument, parameter) in mapping) {
                if (!parameter.name.asString().startsWith("key")) continue
                val keys = (argument as? FirVarargArgumentsExpression)?.arguments ?: listOf(argument)
                for (key in keys.map { it.unwrapArgument() }) {
                    if (key.resolvedType.fullyExpandedType().isSomeFunctionType(context.session)) {
                        reporter.reportOn(key.source, Diagnostics.ORBIT_POINTER_INPUT_LAMBDA_KEY)
                    }
                }
            }
        }
    }

    private val pointerInput = CallableId(FqName("androidx.compose.ui.input.pointer"), Name.identifier("pointerInput"))
}
