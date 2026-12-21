package com.jassycliq.orbit.checks.strings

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
import org.jetbrains.kotlin.fir.FirElement
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.ExpressionCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirLiteralExpressionChecker
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirStringConcatenationCallChecker
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.FirLiteralExpression
import org.jetbrains.kotlin.fir.expressions.FirStringConcatenationCall
import org.jetbrains.kotlin.fir.expressions.FirThrowExpression
import org.jetbrains.kotlin.fir.references.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.declarations.utils.isConst
import org.jetbrains.kotlin.fir.symbols.impl.FirPropertySymbol
import org.jetbrains.kotlin.fir.types.isSubtypeOf
import org.jetbrains.kotlin.fir.types.resolvedType
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.types.ConstantValueKind

/**
 * Jose's rule: no hard-coded user-facing text. UI copy goes in the module's
 * `src/commonMain/composeResources/values/strings.xml` (`stringResource` in UI, `getString` in presenters).
 *
 * Flagged: a string literal or template that reads like text ([UiTextHeuristic]), in main sources.
 * Not flagged: text for developers, meaning arguments of `error`/`require`/`check`/`TODO`/`println`/`assert`,
 * exception constructors, `throw`, `Log.*` and `testTag`, plus annotation arguments and `const val`s.
 * Anything else that is deliberately literal (an icon's vector name, a header value) takes a
 * `// not-ui-text: <why>` comment at the end of its line or on the line above.
 */
object HardCodedUiText : CompileCheck {
    override val name = "ui-strings"
    override val diagnostics = Diagnostics
    override val checksTests = false

    const val MARKER = "not-ui-text"

    override val expressionCheckers = object : ExpressionCheckers() {
        override val literalExpressionCheckers: Set<FirLiteralExpressionChecker> = setOf(LiteralChecker)
        override val stringConcatenationCallCheckers: Set<FirStringConcatenationCallChecker> = setOf(TemplateChecker)
    }

    object Diagnostics : KtDiagnosticsContainer() {
        /** Argument: the text, with template parts as "x". */
        val ORBIT_HARD_CODED_UI_TEXT by error1<PsiElement, String>()

        override fun getRendererFactory(): BaseDiagnosticRendererFactory = Renderers
    }

    private object Renderers : BaseDiagnosticRendererFactory() {
        override val MAP by KtDiagnosticFactoryToRendererMap("OrbitStringChecks") { map ->
            map.put(
                Diagnostics.ORBIT_HARD_CODED_UI_TEXT,
                "Hard-coded user-facing text \"{0}\": move it to src/commonMain/composeResources/values/strings.xml, " +
                    "or mark a line that isn''t UI text with // $MARKER: <why>.",
                CommonRenderers.STRING,
            )
        }
    }

    private object LiteralChecker : FirLiteralExpressionChecker(MppCheckerKind.Common) {
        context(context: CheckerContext, reporter: DiagnosticReporter)
        override fun check(expression: FirLiteralExpression) {
            if (expression.kind != ConstantValueKind.String) return
            // A template's pieces are judged as one string by TemplateChecker.
            if (parentOf(expression) is FirStringConcatenationCall) return
            report(expression.source, expression.value as? String ?: return)
        }
    }

    private object TemplateChecker : FirStringConcatenationCallChecker(MppCheckerKind.Common) {
        context(context: CheckerContext, reporter: DiagnosticReporter)
        override fun check(expression: FirStringConcatenationCall) {
            if (parentOf(expression) is FirStringConcatenationCall) return
            val text = expression.argumentList.arguments.joinToString("") {
                (it as? FirLiteralExpression)?.value as? String ?: UiTextHeuristic.PLACEHOLDER
            }
            report(expression.source, text)
        }
    }

    context(context: CheckerContext, reporter: DiagnosticReporter)
    private fun report(source: KtSourceElement?, text: String) {
        if (source?.kind != KtRealSourceElementKind) return
        if (!UiTextHeuristic.looksLikeText(text)) return
        if (isForDevelopers() || source.hasMarker(MARKER)) return
        reporter.reportOn(source, Diagnostics.ORBIT_HARD_CODED_UI_TEXT, text)
    }

    context(context: CheckerContext)
    private fun parentOf(expression: FirExpression): FirElement? =
        context.containingElements.dropLastWhile { it === expression }.lastOrNull()

    private val developerFunctions = setOf("error", "require", "requireNotNull", "check", "checkNotNull", "TODO", "println", "print", "assert")
    private val kotlinPackages = setOf(FqName("kotlin"), FqName("kotlin.io"), FqName("kotlin.test"))

    /** True inside an annotation, a `const val`, a `throw`, or a call whose text is for developers. */
    context(context: CheckerContext)
    private fun isForDevelopers(): Boolean {
        if (context.containingDeclarations.any { (it as? FirPropertySymbol)?.isConst == true }) return true
        return context.containingElements.any { element ->
            when (element) {
                is FirAnnotation, is FirThrowExpression -> true
                is FirFunctionCall -> element.isForDevelopers()
                else -> false
            }
        }
    }

    context(context: CheckerContext)
    private fun FirFunctionCall.isForDevelopers(): Boolean {
        val symbol = calleeReference.toResolvedCallableSymbol() ?: return false
        val id = symbol.callableId ?: return false
        val name = id.callableName.asString()
        return when {
            id.packageName in kotlinPackages && id.className == null && name in developerFunctions -> true
            name == "testTag" -> true
            id.className?.shortName()?.asString() == "Log" -> true
            symbol is FirConstructorSymbol -> resolvedType.isSubtypeOf(context.session.builtinTypes.throwableType.coneType, context.session)
            else -> false
        }
    }
}
