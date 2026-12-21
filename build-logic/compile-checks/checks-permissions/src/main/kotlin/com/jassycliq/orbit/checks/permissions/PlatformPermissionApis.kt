package com.jassycliq.orbit.checks.permissions

import com.jassycliq.orbit.checks.CompileCheck
import com.jassycliq.orbit.checks.hasMarker
import org.jetbrains.kotlin.KtRealSourceElementKind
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
import org.jetbrains.kotlin.fir.symbols.impl.FirConstructorSymbol
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.coneType

/**
 * Permission checks and requests go through `Permissions` (:core:permissions), whose Android implementation in
 * :data:permissions:impl is the only code that calls the platform for them. Elsewhere these fail the compile:
 * `checkSelfPermission` & co., `requestPermissions`, `shouldShowRequestPermissionRationale`, the
 * `RequestPermission(s)` result contracts, `BiometricManager.canAuthenticate`, `canRequestPackageInstalls` and
 * `areNotificationsEnabled`. A site that really needs one takes `// permissions-ok: <why>`.
 */
object PlatformPermissionApis : CompileCheck {
    override val name = "permission-apis"
    override val diagnostics = Diagnostics
    override val checksTests = false

    const val MARKER = "permissions-ok"

    override val expressionCheckers = object : ExpressionCheckers() {
        override val functionCallCheckers: Set<FirFunctionCallChecker> = setOf(Calls)
    }

    object Diagnostics : KtDiagnosticsContainer() {
        /** Argument: the API called. */
        val ORBIT_PERMISSION_API by error1<PsiElement, String>()

        override fun getRendererFactory(): BaseDiagnosticRendererFactory = Renderers
    }

    private object Renderers : BaseDiagnosticRendererFactory() {
        override val MAP by KtDiagnosticFactoryToRendererMap("OrbitPermissionApiChecks") { map ->
            map.put(
                Diagnostics.ORBIT_PERMISSION_API,
                "Calls {0} directly. Check and request permissions through the injected Permissions " +
                    "(:core:permissions); a site that really needs the platform API takes // $MARKER: <why>.",
                CommonRenderers.STRING,
            )
        }
    }

    /** Classes whose permission members are off limits (members are matched by name, so overrides count too). */
    private val owners = setOf(
        "android/content/Context",
        "android/content/ContextWrapper",
        "android/app/Activity",
        "android/app/Fragment",
        "androidx/fragment/app/Fragment",
        "androidx/core/content/ContextCompat",
        "androidx/core/content/PermissionChecker",
        "androidx/core/app/ActivityCompat",
        "android/hardware/biometrics/BiometricManager",
        "androidx/biometric/BiometricManager",
        "android/content/pm/PackageManager",
        "android/app/NotificationManager",
        "androidx/core/app/NotificationManagerCompat",
    )

    private val members = setOf(
        "checkSelfPermission",
        "checkCallingOrSelfPermission",
        "checkPermission",
        "requestPermissions",
        "shouldShowRequestPermissionRationale",
        "canAuthenticate",
        "canRequestPackageInstalls",
        "areNotificationsEnabled",
    )

    /** Result contracts that show the system permission dialog; flagged where they're built. */
    private val contracts = setOf(
        "androidx/activity/result/contract/ActivityResultContracts.RequestPermission",
        "androidx/activity/result/contract/ActivityResultContracts.RequestMultiplePermissions",
    )

    private object Calls : FirFunctionCallChecker(MppCheckerKind.Common) {
        context(context: CheckerContext, reporter: DiagnosticReporter)
        override fun check(expression: FirFunctionCall) {
            val symbol = expression.calleeReference.toResolvedCallableSymbol() ?: return
            val api = if (symbol is FirConstructorSymbol) {
                val built = symbol.resolvedReturnTypeRef.coneType.classId?.asString() ?: return
                built.takeIf { it in contracts }?.substringAfterLast('/') ?: return
            } else {
                val owner = symbol.callableId?.classId?.asString() ?: return
                val name = symbol.callableId?.callableName?.asString() ?: return
                if (name !in members || owner !in owners) return
                "${owner.substringAfterLast('/')}.$name"
            }
            val source = expression.source ?: return
            if (source.kind != KtRealSourceElementKind || source.hasMarker(MARKER)) return
            reporter.reportOn(source, Diagnostics.ORBIT_PERMISSION_API, api)
        }
    }
}
