package com.jassycliq.orbit.checks.designsystem

import com.jassycliq.orbit.checks.CompileCheck
import com.jassycliq.orbit.checks.hasMarker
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
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.DeclarationCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirFileChecker
import org.jetbrains.kotlin.fir.declarations.FirFile

/**
 * Jose's rule: screens use the `:core:designsystem` wrappers (throttleFirst on taps, loading states, Orbit
 * styling), not the raw Material components they wrap. Flags an import of anything in
 * [DesignSystemWrappers.BANNED], including a star import of a banned package. The wrappers themselves import the
 * raw API with a `// ds-wrapper` comment on the import line.
 */
object RawDesignSystemImports : CompileCheck {
    override val name = "design-system-imports"
    override val diagnostics = Diagnostics
    override val checksTests = false

    const val MARKER = "ds-wrapper"

    override val declarationCheckers = object : DeclarationCheckers() {
        override val fileCheckers: Set<FirFileChecker> = setOf(Checker)
    }

    object Diagnostics : KtDiagnosticsContainer() {
        /** Arguments: the raw API, what to use instead. */
        val ORBIT_RAW_DESIGN_SYSTEM_IMPORT by error2<PsiElement, String, String>()

        override fun getRendererFactory(): BaseDiagnosticRendererFactory = Renderers
    }

    private object Renderers : BaseDiagnosticRendererFactory() {
        override val MAP by KtDiagnosticFactoryToRendererMap("OrbitDesignSystemChecks") { map ->
            map.put(
                Diagnostics.ORBIT_RAW_DESIGN_SYSTEM_IMPORT,
                "{0} has a :core:designsystem wrapper (throttleFirst, loading states, ...): use {1}. " +
                    "A wrapper''s own import of the raw API takes // $MARKER.",
                CommonRenderers.STRING,
                CommonRenderers.STRING,
            )
        }
    }

    private object Checker : FirFileChecker(MppCheckerKind.Common) {
        context(context: CheckerContext, reporter: DiagnosticReporter)
        override fun check(declaration: FirFile) {
            for (import in declaration.imports) {
                val fqName = import.importedFqName?.asString() ?: continue
                val name = if (import.isAllUnder) "$fqName.*" else fqName
                val replacement = DesignSystemWrappers.BANNED[name] ?: continue
                val source = import.source ?: continue
                if (source.hasMarker(MARKER)) continue
                reporter.reportOn(source, Diagnostics.ORBIT_RAW_DESIGN_SYSTEM_IMPORT, name, replacement)
            }
        }
    }
}
