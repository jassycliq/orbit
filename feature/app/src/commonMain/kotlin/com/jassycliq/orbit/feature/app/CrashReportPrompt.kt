package com.jassycliq.orbit.feature.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import com.jassycliq.orbit.core.designsystem.components.OrbitAlertDialog
import com.jassycliq.orbit.core.designsystem.components.rememberShareText
import com.jassycliq.orbit.data.diagnostics.CrashReports
import com.jassycliq.orbit.feature.app.resources.Res
import com.jassycliq.orbit.feature.app.resources.crash_report_message
import com.jassycliq.orbit.feature.app.resources.crash_report_not_now
import com.jassycliq.orbit.feature.app.resources.crash_report_share
import com.jassycliq.orbit.feature.app.resources.crash_report_title
import org.jetbrains.compose.resources.stringResource

/**
 * After a crash, the next launch offers the crash report once: Share sends it through the share sheet (the
 * clipboard on desktop) so it can be pasted into a chat or an issue, and either button forgets it.
 */
@Composable
internal fun CrashReportPrompt(crashes: CrashReports) {
    val report = crashes.lastCrash.collectAsState().value ?: return
    val share = rememberShareText()
    OrbitAlertDialog(
        title = stringResource(Res.string.crash_report_title),
        message = stringResource(Res.string.crash_report_message),
        confirmLabel = stringResource(Res.string.crash_report_share),
        onConfirm = {
            share(report)
            crashes.dismiss()
        },
        onDismiss = crashes::dismiss,
        dismissLabel = stringResource(Res.string.crash_report_not_now),
    )
}
