package com.jassycliq.orbit.core.media

import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.coroutines.runSuspendCatching
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.toast_saved
import com.jassycliq.orbit.core.media.resources.Res
import com.jassycliq.orbit.core.media.resources.media_save_failed
import com.jassycliq.orbit.core.media.resources.media_save_failed_reason
import com.jassycliq.orbit.core.media.resources.media_saved_some
import com.jassycliq.orbit.core.model.SaveOutcome
import com.jassycliq.orbit.core.model.SaveRequest
import org.jetbrains.compose.resources.getString

/**
 * Downloads media into the user's gallery. v.redd.it videos are saved with their sound: Reddit serves the
 * audio as a separate DASH track, so Android muxes the two back together.
 */
fun interface MediaSaver {
    /** Throws when the download or the write fails. */
    suspend fun save(request: SaveRequest)
}

@Composable
expect fun rememberMediaSaver(): MediaSaver

/** Saves each file in turn (Apollo's Save All Media); a failed file doesn't stop the rest. */
suspend fun MediaSaver.saveAll(requests: List<SaveRequest>): SaveOutcome {
    var lastError: String? = null
    var saved = 0
    for (request in requests) {
        runSuspendCatching { save(request) }
            .onSuccess { saved++ }
            .onFailure { lastError = it.message }
    }
    return SaveOutcome(saved, requests.size, lastError)
}

/** The banner after a save: Apollo's "Saved!", a partial count, or why it failed. */
suspend fun SaveOutcome.message(): String = when {
    allSaved -> getString(DsRes.string.toast_saved)
    saved > 0 -> getString(Res.string.media_saved_some, saved, total)
    else -> lastError?.let { getString(Res.string.media_save_failed_reason, it) } ?: getString(Res.string.media_save_failed)
}
