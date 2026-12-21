package com.jassycliq.orbit.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.jassycliq.orbit.core.coroutines.PresenterScope
import com.jassycliq.orbit.data.update.AppUpdater
import com.jassycliq.orbit.data.update.UpdateCheck

/** The Check for updates row: this build's [version] and what the last tap found. */
data class UpdateCheckStatus(val version: String, val progress: UpdateCheckProgress = UpdateCheckProgress.NotChecked)

enum class UpdateCheckProgress { NotChecked, Checking, UpToDate, Available, Failed }

/**
 * The row's status for a settings presenter, plus the action its tap runs. Null when this build can't update
 * itself (debug and desktop builds), so the row hides. A newer build shows up as the app-wide update dialog.
 */
internal class UpdateChecker(val status: UpdateCheckStatus?, val check: () -> Unit)

@Composable
internal fun rememberUpdateCheck(updater: AppUpdater, scope: PresenterScope): UpdateChecker {
    var progress by remember { mutableStateOf(UpdateCheckProgress.NotChecked) }
    val status = updater.installedVersion?.let { UpdateCheckStatus(it, progress) }
    return UpdateChecker(status) {
        if (status != null && progress != UpdateCheckProgress.Checking) {
            progress = UpdateCheckProgress.Checking
            scope.launch(onError = { progress = UpdateCheckProgress.Failed }) {
                progress = when (updater.checkNow()) {
                    UpdateCheck.UpToDate -> UpdateCheckProgress.UpToDate
                    UpdateCheck.Available -> UpdateCheckProgress.Available
                    UpdateCheck.Failed -> UpdateCheckProgress.Failed
                }
            }
        }
    }
}
