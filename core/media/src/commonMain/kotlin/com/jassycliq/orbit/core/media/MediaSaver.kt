package com.jassycliq.orbit.core.media

import com.jassycliq.orbit.core.coroutines.runSuspendCatching
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.toast_saved
import com.jassycliq.orbit.core.media.resources.Res
import com.jassycliq.orbit.core.media.resources.media_save_failed
import com.jassycliq.orbit.core.media.resources.media_save_failed_reason
import com.jassycliq.orbit.core.media.resources.media_save_not_allowed
import com.jassycliq.orbit.core.media.resources.media_saved_some
import com.jassycliq.orbit.core.model.SaveOutcome
import com.jassycliq.orbit.core.model.SaveRequest
import org.jetbrains.compose.resources.getString

/**
 * Downloads media into the user's gallery; injected (AppScope), bound per platform. v.redd.it videos are saved
 * with their sound: Reddit serves the audio as a separate DASH track, so Android muxes the two back together.
 * Android 9 asks for storage first (Permission.SaveToGallery, through Permissions).
 */
fun interface MediaSaver {
    /** Throws when the download or the write fails, or the user doesn't allow saving. */
    suspend fun save(request: SaveRequest)
}

/** The user didn't allow saving to the gallery (Android 9's storage permission). */
class SaveNotAllowedException : Exception()

/**
 * Saves each file in turn (Apollo's Save All Media); a failed file doesn't stop the rest, but a refused
 * permission does (asking again for every file would only nag).
 */
suspend fun MediaSaver.saveAll(requests: List<SaveRequest>): SaveOutcome {
    var lastError: String? = null
    var saved = 0
    for (request in requests) {
        val result = runSuspendCatching { save(request) }
        if (result.exceptionOrNull() is SaveNotAllowedException) {
            return SaveOutcome(saved, requests.size, getString(Res.string.media_save_not_allowed))
        }
        result.onSuccess { saved++ }.onFailure { lastError = it.message }
    }
    return SaveOutcome(saved, requests.size, lastError)
}

/** The banner after a save: Apollo's "Saved!", a partial count, or why it failed. */
suspend fun SaveOutcome.message(): String = when {
    allSaved -> getString(DsRes.string.toast_saved)
    saved > 0 -> getString(Res.string.media_saved_some, saved, total)
    else -> lastError?.let { getString(Res.string.media_save_failed_reason, it) } ?: getString(Res.string.media_save_failed)
}
