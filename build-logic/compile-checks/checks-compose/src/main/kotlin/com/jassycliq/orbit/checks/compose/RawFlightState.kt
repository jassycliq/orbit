package com.jassycliq.orbit.checks.compose

import com.jassycliq.orbit.checks.CompileCheck
import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.KtDiagnosticsContainer
import org.jetbrains.kotlin.diagnostics.error1
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.diagnostics.rendering.CommonRenderers
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.ExpressionCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirPropertyAccessExpressionChecker
import org.jetbrains.kotlin.fir.expressions.FirPropertyAccessExpression
import org.jetbrains.kotlin.fir.references.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.resolvedType
import org.jetbrains.kotlin.fir.types.type
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

/**
 * Whether media is still flying has one answer, `MediaFlight` in `:core:designsystem`. Compose has several, which come
 * true at different moments (and `isTransitionActive` is about the whole window), so code that picks one of its own hands
 * over too early or too late.
 *
 * ```
 * if (shared.isTransitionActive) ...                                // error
 * if (scope.transition.targetState == EnterExitState.PostExit) ...  // error
 * if (currentMediaFlight().phase == FlightPhase.Landing) ...        // ok
 * ```
 *
 * The design system's own modules opt out, as that's where the answer is made. Transitions of a module's own states are fine.
 */
object RawFlightState : CompileCheck {
    override val name = "raw-flight-state"
    override val diagnostics = Diagnostics
    override val checksTests = false

    override val expressionCheckers = object : ExpressionCheckers() {
        override val propertyAccessExpressionCheckers: Set<FirPropertyAccessExpressionChecker> = setOf(Checker)
    }

    object Diagnostics : KtDiagnosticsContainer() {
        /** Argument: the property that was read. */
        val ORBIT_RAW_FLIGHT_STATE by error1<PsiElement, String>()

        override fun getRendererFactory(): BaseDiagnosticRendererFactory = Renderers
    }

    private object Renderers : BaseDiagnosticRendererFactory() {
        override val MAP by KtDiagnosticFactoryToRendererMap("OrbitCompileChecks") { map ->
            map.put(
                Diagnostics.ORBIT_RAW_FLIGHT_STATE,
                "Compose''s ''{0}'' isn''t when media has landed or a screen has settled. Ask the MediaFlight (currentMediaFlight(), " +
                    "OnFlightLanded) or, for other screens, isScreenSettled in :core:designsystem.",
                CommonRenderers.STRING,
            )
        }
    }

    private object Checker : FirPropertyAccessExpressionChecker(MppCheckerKind.Common) {
        context(context: CheckerContext, reporter: DiagnosticReporter)
        override fun check(expression: FirPropertyAccessExpression) {
            val callable = expression.calleeReference.toResolvedCallableSymbol()?.callableId ?: return
            val name = callable.callableName.asString()
            val isRaw = when (callable.classId) {
                sharedTransitionScope -> name == "isTransitionActive"
                transition -> name in transitionState && expression.isOfVisibility()
                else -> false
            }
            if (isRaw) reporter.reportOn(expression.source, Diagnostics.ORBIT_RAW_FLIGHT_STATE, name)
        }

        /** Read from a `Transition<EnterExitState>`, which is a screen or element coming and going. */
        context(context: CheckerContext)
        private fun FirPropertyAccessExpression.isOfVisibility(): Boolean {
            val receiver = dispatchReceiver?.resolvedType?.fullyExpandedType() ?: return false
            return receiver.typeArguments.firstOrNull()?.type?.classId == enterExitState
        }
    }

    private val transitionState = setOf("currentState", "targetState", "isRunning")
    private val sharedTransitionScope = ClassId(FqName("androidx.compose.animation"), Name.identifier("SharedTransitionScope"))
    private val transition = ClassId(FqName("androidx.compose.animation.core"), Name.identifier("Transition"))
    private val enterExitState = ClassId(FqName("androidx.compose.animation"), Name.identifier("EnterExitState"))
}
