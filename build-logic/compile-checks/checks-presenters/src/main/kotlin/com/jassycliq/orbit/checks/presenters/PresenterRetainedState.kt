package com.jassycliq.orbit.checks.presenters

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
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.references.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.resolve.fullyExpandedType
import org.jetbrains.kotlin.fir.symbols.impl.FirFunctionSymbol
import org.jetbrains.kotlin.fir.types.ConeClassLikeType
import org.jetbrains.kotlin.fir.types.lowerBoundIfFlexible
import org.jetbrains.kotlin.fir.types.resolvedType
import org.jetbrains.kotlin.name.CallableId
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

/**
 * A screen leaves composition while another one covers it (the media viewer and the composer open over the whole
 * tab shell; switching tabs swaps a tab's stack out) and comes back with a new composition of its presenter.
 * Plain `remember` state starts over then: the screen reloads, flashes its defaults and loses its place. Circuit's
 * retained state survives the trip (and `rememberSaveable` does too), so presenters keep their state there.
 *
 * Flagged in `*Presenter.kt` files:
 * - `remember { mutableStateOf(...) }` and the other mutable snapshot holders (`mutableIntStateOf`,
 *   `mutableStateListOf`, `mutableStateMapOf`, ...): use `rememberRetained` (or `rememberSaveable`).
 * - `flow.collectAsState(initial)`: use `collectAsRetainedState(initial)`, which keeps the last value instead of
 *   showing `initial` for a frame. `stateFlow.collectAsState()` is fine: it starts from the current value.
 * - `produceState(...)`: use `produceRetainedState`.
 * Derived values (`remember(keys) { compute() }`, `remember { derivedStateOf { } }`) are fine: they're rebuilt
 * from the retained state. Loads that should run once per key take `scope.LaunchedRetainedEffect`.
 * A site that really wants to start over takes `// presenter-state-ok: <why>`.
 */
object PresenterRetainedState : CompileCheck {
    override val name = "presenter-state"
    override val diagnostics = Diagnostics
    override val checksTests = false

    const val MARKER = "presenter-state-ok"

    override val expressionCheckers = object : ExpressionCheckers() {
        override val functionCallCheckers: Set<FirFunctionCallChecker> = setOf(Calls)
    }

    object Diagnostics : KtDiagnosticsContainer() {
        /** Argument: what's wrong and what to use instead. */
        val ORBIT_PRESENTER_STATE by error1<PsiElement, String>()

        override fun getRendererFactory(): BaseDiagnosticRendererFactory = Renderers
    }

    private object Renderers : BaseDiagnosticRendererFactory() {
        override val MAP by KtDiagnosticFactoryToRendererMap("OrbitPresenterChecks") { map ->
            map.put(
                Diagnostics.ORBIT_PRESENTER_STATE,
                "{0}. Presenter state must survive the screen sitting in the back stack (see CLAUDE.md); " +
                    "a site that really wants to start over takes // $MARKER: <why>.",
                CommonRenderers.STRING,
            )
        }
    }

    private val runtime = FqName("androidx.compose.runtime")
    private val snapshots = FqName("androidx.compose.runtime.snapshots")
    private val remember = CallableId(runtime, Name.identifier("remember"))
    private val collectAsState = CallableId(runtime, Name.identifier("collectAsState"))
    private val produceState = CallableId(runtime, Name.identifier("produceState"))

    /** What `remember` may not hold in a presenter: state a screen writes to, which would start over. */
    private val mutableHolders: Set<ClassId> =
        listOf("MutableState", "MutableIntState", "MutableLongState", "MutableFloatState", "MutableDoubleState")
            .map { ClassId(runtime, Name.identifier(it)) }
            .toSet() +
            listOf("SnapshotStateList", "SnapshotStateMap", "SnapshotStateSet").map { ClassId(snapshots, Name.identifier(it)) }

    private object Calls : FirFunctionCallChecker(MppCheckerKind.Common) {
        context(context: CheckerContext, reporter: DiagnosticReporter)
        override fun check(expression: FirFunctionCall) {
            if (context.containingFile?.name?.endsWith("Presenter.kt") != true) return
            val symbol = expression.calleeReference.toResolvedCallableSymbol() ?: return
            when (symbol.callableId) {
                remember -> {
                    val type = expression.resolvedType.fullyExpandedType().lowerBoundIfFlexible()
                    val classId = (type as? ConeClassLikeType)?.lookupTag?.classId ?: return
                    if (classId in mutableHolders) {
                        report(expression.source, "remember { ${classId.shortClassName} } starts over when the screen comes back; use rememberRetained")
                    }
                }
                collectAsState -> {
                    val takesInitial = (symbol as? FirFunctionSymbol<*>)?.valueParameterSymbols?.any { it.name.asString() == "initial" } == true
                    if (takesInitial) {
                        report(expression.source, "collectAsState(initial) shows the initial value again when the screen comes back; use collectAsRetainedState")
                    }
                }
                produceState -> report(expression.source, "produceState starts over when the screen comes back; use produceRetainedState")
                else -> Unit
            }
        }
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun report(source: KtSourceElement?, message: String) {
        if (source?.kind != KtRealSourceElementKind || source.hasMarker(MARKER)) return
        reporter.reportOn(source, Diagnostics.ORBIT_PRESENTER_STATE, message)
    }
}
