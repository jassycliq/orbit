package com.jassycliq.orbit.checks.coroutines

import com.jassycliq.orbit.checks.CompileCheck
import com.jassycliq.orbit.checks.hasMarker
import org.jetbrains.kotlin.KtRealSourceElementKind
import org.jetbrains.kotlin.KtSourceElement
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
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirPropertyAccessExpressionChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirResolvedQualifierChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirTryExpressionChecker
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.FirPropertyAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirResolvedQualifier
import org.jetbrains.kotlin.fir.expressions.FirTryExpression
import org.jetbrains.kotlin.fir.references.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.lowerBoundIfFlexible
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

/**
 * Jose's rule: coroutine scopes, dispatchers and failure handling come from DI (`:core:coroutines`), so code
 * elsewhere doesn't build its own scopes or hand-roll the try/catch-CancellationException dance.
 *
 * Flagged, outside `:core:coroutines`:
 * - `CoroutineScope(...)`, `MainScope()`, `GlobalScope`, `SupervisorJob()`: inject `PresenterScopes` or the
 *   `@AppCoroutineScope` scope instead.
 * - `Dispatchers.Main/IO/Default/Unconfined`: inject `OrbitDispatchers` (or read `LocalOrbitDispatchers`).
 * - `rememberCoroutineScope()` in a `*Presenter.kt` file: use `PresenterScopes.rememberScope`. UI code may still
 *   use it for animations, which need the composition's frame clock.
 * - `catch (e: CancellationException)` (or a subclass): let the scope's handler take the failure, or pass `onError`.
 * A site that really needs one takes a `// coroutines-ok: <why>` comment at the end of its line or on the line above.
 */
object AdHocCoroutineScopes : CompileCheck {
    override val name = "coroutine-scopes"
    override val diagnostics = Diagnostics
    override val checksTests = false

    const val MARKER = "coroutines-ok"

    override val expressionCheckers = object : ExpressionCheckers() {
        override val functionCallCheckers: Set<FirFunctionCallChecker> = setOf(Calls)
        override val propertyAccessExpressionCheckers: Set<FirPropertyAccessExpressionChecker> = setOf(DispatcherAccess)
        override val resolvedQualifierCheckers: Set<FirResolvedQualifierChecker> = setOf(GlobalScopeUse)
        override val tryExpressionCheckers: Set<FirTryExpressionChecker> = setOf(CancellationCatch)
    }

    object Diagnostics : KtDiagnosticsContainer() {
        /** Argument: what's wrong and what to use instead. */
        val ORBIT_AD_HOC_COROUTINES by error1<PsiElement, String>()

        override fun getRendererFactory(): BaseDiagnosticRendererFactory = Renderers
    }

    private object Renderers : BaseDiagnosticRendererFactory() {
        override val MAP by KtDiagnosticFactoryToRendererMap("OrbitCoroutineChecks") { map ->
            map.put(
                Diagnostics.ORBIT_AD_HOC_COROUTINES,
                "{0}. Coroutine scopes, dispatchers and error handling come from :core:coroutines (see CLAUDE.md); " +
                    "a site that really needs its own takes // $MARKER: <why>.",
                CommonRenderers.STRING,
            )
        }
    }

    private val coroutines = FqName("kotlinx.coroutines")
    private fun coroutinesFun(name: String) = CallableId(coroutines, Name.identifier(name))

    private val scopeBuilders = mapOf(
        coroutinesFun("CoroutineScope") to "Builds its own CoroutineScope; inject PresenterScopes or @AppCoroutineScope",
        coroutinesFun("MainScope") to "Builds its own CoroutineScope; inject PresenterScopes or @AppCoroutineScope",
        coroutinesFun("SupervisorJob") to "Builds its own Job; inject PresenterScopes or @AppCoroutineScope",
    )
    private val rememberCoroutineScope = CallableId(FqName("androidx.compose.runtime"), Name.identifier("rememberCoroutineScope"))
    private val dispatchers = ClassId(coroutines, Name.identifier("Dispatchers"))
    private val dispatcherNames = setOf("Main", "IO", "Default", "Unconfined")
    private val globalScope = ClassId(coroutines, Name.identifier("GlobalScope"))

    private object Calls : FirFunctionCallChecker(MppCheckerKind.Common) {
        context(context: CheckerContext, reporter: DiagnosticReporter)
        override fun check(expression: FirFunctionCall) {
            val id = expression.calleeReference.toResolvedCallableSymbol()?.callableId ?: return
            scopeBuilders[id]?.let { return report(expression.source, it) }
            if (id == rememberCoroutineScope && context.containingFile?.name?.endsWith("Presenter.kt") == true) {
                report(expression.source, "Presenter uses rememberCoroutineScope(); use PresenterScopes.rememberScope")
            }
        }
    }

    private object DispatcherAccess : FirPropertyAccessExpressionChecker(MppCheckerKind.Common) {
        context(context: CheckerContext, reporter: DiagnosticReporter)
        override fun check(expression: FirPropertyAccessExpression) {
            val id = expression.calleeReference.toResolvedCallableSymbol()?.callableId ?: return
            val name = id.callableName.asString()
            if (name !in dispatcherNames) return
            // Dispatchers.Main/Default/Unconfined are members; Dispatchers.IO is an extension in kotlinx.coroutines.
            if (id.classId == dispatchers || id.classId == null && id.packageName == coroutines && name == "IO") {
                report(expression.source, "Reads Dispatchers.$name directly; inject OrbitDispatchers or use LocalOrbitDispatchers")
            }
        }
    }

    private object GlobalScopeUse : FirResolvedQualifierChecker(MppCheckerKind.Common) {
        context(context: CheckerContext, reporter: DiagnosticReporter)
        override fun check(expression: FirResolvedQualifier) {
            if (expression.qualifierSymbol?.classId == globalScope) report(expression.source, "Uses GlobalScope; inject @AppCoroutineScope")
        }
    }

    private object CancellationCatch : FirTryExpressionChecker(MppCheckerKind.Common) {
        context(context: CheckerContext, reporter: DiagnosticReporter)
        override fun check(expression: FirTryExpression) {
            for (catch in expression.catches) {
                val type = catch.parameter.returnTypeRef.coneType.fullyExpandedType().lowerBoundIfFlexible()
                val classId = (type as? ConeClassLikeType)?.lookupTag?.classId ?: continue
                if (classId.shortClassName.asString().endsWith("CancellationException")) {
                    report(
                        catch.parameter.source,
                        "Hand-rolled coroutine try/catch; pass onError to launch/LaunchedEffect or let the scope's handler report it",
                    )
                }
            }
        }
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun report(source: KtSourceElement?, message: String) {
        if (source?.kind != KtRealSourceElementKind || source.hasMarker(MARKER)) return
        reporter.reportOn(source, Diagnostics.ORBIT_AD_HOC_COROUTINES, message)
    }
}
