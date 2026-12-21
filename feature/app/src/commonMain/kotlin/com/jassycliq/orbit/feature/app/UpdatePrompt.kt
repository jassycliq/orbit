package com.jassycliq.orbit.feature.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import com.jassycliq.orbit.core.designsystem.components.OrbitAlertDialog
import com.jassycliq.orbit.data.update.AppUpdater
import com.jassycliq.orbit.data.update.UpdateState
import com.jassycliq.orbit.feature.app.resources.Res
import com.jassycliq.orbit.feature.app.resources.update_available_message
import com.jassycliq.orbit.feature.app.resources.update_available_title
import com.jassycliq.orbit.feature.app.resources.update_failed_message
import com.jassycliq.orbit.feature.app.resources.update_failed_title
import com.jassycliq.orbit.feature.app.resources.update_install
import com.jassycliq.orbit.feature.app.resources.update_later
import com.jassycliq.orbit.feature.app.resources.update_retry
import org.jetbrains.compose.resources.stringResource

/**
 * Offers a newer CI build: the app checks once per launch (and again from Settings › Check for updates), never
 * on a timer. Update streams it into the system installer (the button shows loading meanwhile), Later hides it
 * until an even newer build ships. Debug and desktop builds never see it.
 */
@Composable
internal fun UpdatePrompt(updater: AppUpdater) {
    LaunchedEffect(updater) { updater.checkOnLaunch() }
    when (val state = updater.state.collectAsState().value) {
        UpdateState.Idle -> Unit
        is UpdateState.Available -> OfferDialog(state.update.versionName, state.update.notes, downloading = false, updater = updater)
        is UpdateState.Downloading -> OfferDialog(state.update.versionName, state.update.notes, downloading = true, updater = updater)
        is UpdateState.Failed -> OrbitAlertDialog(
            title = stringResource(Res.string.update_failed_title),
            message = stringResource(Res.string.update_failed_message),
            confirmLabel = stringResource(Res.string.update_retry),
            onConfirm = updater::install,
            onDismiss = updater::dismiss,
            dismissLabel = stringResource(Res.string.update_later),
        )
    }
}

@Composable
private fun OfferDialog(versionName: String, notes: String, downloading: Boolean, updater: AppUpdater) {
    OrbitAlertDialog(
        title = stringResource(Res.string.update_available_title, versionName),
        message = notes.ifBlank { stringResource(Res.string.update_available_message) },
        confirmLabel = stringResource(Res.string.update_install),
        onConfirm = updater::install,
        // While the APK streams in, the dialog stays up so the loading button keeps showing progress.
        onDismiss = { if (!downloading) updater.dismiss() },
        dismissLabel = stringResource(Res.string.update_later),
        confirmLoading = downloading,
        dismissEnabled = !downloading,
    )
}
