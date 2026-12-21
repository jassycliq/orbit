package com.jassycliq.orbit.checks.permissions

import com.jassycliq.orbit.checks.CompileCheck
import com.jassycliq.orbit.checks.ModuleFacts
import com.jassycliq.orbit.checks.moduleFacts
import org.jetbrains.kotlin.KtRealSourceElementKind
import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.KtDiagnosticsContainer
import org.jetbrains.kotlin.diagnostics.error2
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.diagnostics.rendering.CommonRenderers
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.expression.ExpressionCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.expression.FirFunctionCallChecker
import org.jetbrains.kotlin.fir.declarations.getAnnotationByClassId
import org.jetbrains.kotlin.fir.expressions.FirCollectionLiteral
import org.jetbrains.kotlin.fir.expressions.FirExpression
import org.jetbrains.kotlin.fir.expressions.FirFunctionCall
import org.jetbrains.kotlin.fir.expressions.FirLiteralExpression
import org.jetbrains.kotlin.fir.expressions.FirNamedArgumentExpression
import org.jetbrains.kotlin.fir.expressions.FirPropertyAccessExpression
import org.jetbrains.kotlin.fir.expressions.FirVarargArgumentsExpression
import org.jetbrains.kotlin.fir.expressions.arguments
import org.jetbrains.kotlin.fir.expressions.unwrapArgument
import org.jetbrains.kotlin.fir.references.toResolvedCallableSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirEnumEntrySymbol
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

/**
 * A permission is declared by the module that uses it: passing a `Permission` entry (any enum entry carrying
 * `@AndroidManifest`) to a call needs each of its `<uses-permission>` names in this module's
 * `src/androidMain/AndroidManifest.xml`. The Gradle plugin reads that manifest and hands the names to the compiler
 * (`manifest-permission` facts), so forgetting one fails the compile instead of crashing on the phone (the app
 * lock's USE_BIOMETRIC SecurityException). A `when` over the entries isn't a use, so the framework's own mapping
 * code isn't flagged. Shipped code only: tests use fake permissions.
 */
object UndeclaredPermission : CompileCheck {
    override val name = "permission-manifest"
    override val diagnostics = Diagnostics
    override val checksTests = false

    val ANDROID_MANIFEST = ClassId(FqName("com.jassycliq.orbit.core.permissions"), Name.identifier("AndroidManifest"))
    private val NAMES = Name.identifier("names")

    override val expressionCheckers = object : ExpressionCheckers() {
        override val functionCallCheckers: Set<FirFunctionCallChecker> = setOf(Uses)
    }

    object Diagnostics : KtDiagnosticsContainer() {
        /** Arguments: the entry used, the missing manifest names. */
        val ORBIT_PERMISSION_NOT_DECLARED by error2<PsiElement, String, String>()

        override fun getRendererFactory(): BaseDiagnosticRendererFactory = Renderers
    }

    private object Renderers : BaseDiagnosticRendererFactory() {
        override val MAP by KtDiagnosticFactoryToRendererMap("OrbitPermissionChecks") { map ->
            map.put(
                Diagnostics.ORBIT_PERMISSION_NOT_DECLARED,
                "{0} needs {1} in this module''s src/androidMain/AndroidManifest.xml: a permission is declared by the " +
                    "module that uses it (see :core:permissions Permission).",
                CommonRenderers.STRING,
                CommonRenderers.STRING,
            )
        }
    }

    private object Uses : FirFunctionCallChecker(MppCheckerKind.Common) {
        context(context: CheckerContext, reporter: DiagnosticReporter)
        override fun check(expression: FirFunctionCall) {
            for (argument in expression.arguments) {
                val access = argument.unwrapArgument() as? FirPropertyAccessExpression ?: continue
                val entry = access.calleeReference.toResolvedCallableSymbol() as? FirEnumEntrySymbol ?: continue
                val annotation = entry.getAnnotationByClassId(ANDROID_MANIFEST, context.session) ?: continue
                val needed = annotation.argumentMapping.mapping[NAMES]?.strings().orEmpty()
                val declared = context.session.moduleFacts.values(ModuleFacts.MANIFEST_PERMISSION)
                val missing = needed.filterNot { it in declared }
                if (missing.isEmpty()) continue
                val source = access.source ?: continue
                if (source.kind != KtRealSourceElementKind) continue
                val used = "${entry.callableId.classId?.shortClassName?.asString()}.${entry.callableId.callableName}"
                val tags = missing.joinToString(" and ") { "<uses-permission android:name=\"$it\" />" }
                reporter.reportOn(source, Diagnostics.ORBIT_PERMISSION_NOT_DECLARED, used, tags)
            }
        }
    }

    /** String constants in an annotation argument (a vararg, an array literal or a single string). */
    private fun FirExpression.strings(): List<String> = when (this) {
        is FirLiteralExpression -> listOfNotNull(value as? String)
        is FirVarargArgumentsExpression -> arguments.flatMap { it.strings() }
        is FirCollectionLiteral -> argumentList.arguments.flatMap { it.strings() }
        is FirNamedArgumentExpression -> expression.strings()
        else -> emptyList()
    }
}
