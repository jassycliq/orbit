package com.jassycliq.orbit.feature.composer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.jassycliq.orbit.core.model.MentionKind
import com.jassycliq.orbit.core.model.MentionQuery
import com.jassycliq.orbit.core.model.Mentions
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.SubmitOptions
import com.jassycliq.orbit.core.model.compactCount
import com.jassycliq.orbit.data.reddit.RedditRepository
import com.jassycliq.orbit.data.reddit.SubmitRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/*
 * The composer's background lookups, as small state producers the presenter composes: the user's
 * subscriptions (the first, instant source of r/ suggestions), remote autocomplete, and the picked
 * subreddit's flair rules. Lookups are best-effort: a failure just means no suggestions.
 */

private const val TYPING_DEBOUNCE_MS = 250L
private const val SUBREDDIT_SETTLE_MS = 600L
private const val MAX_SUGGESTIONS = 8

/** Loaded once, only when something needs it. Empty when signed out. */
@Composable
internal fun rememberSubscriptions(reddit: RedditRepository, needed: Boolean): State<List<Subreddit>> =
    produceState(emptyList(), needed) {
        if (needed && value.isEmpty()) value = quietly { reddit.subscriptions() }.orEmpty()
    }

/** Suggestions for the mention before the caret: matching subscriptions first, then Reddit's autocomplete. */
@Composable
internal fun rememberMentionSuggestions(
    mention: MentionQuery?,
    subscriptions: List<Subreddit>,
    submit: SubmitRepository,
): MentionSuggestions? {
    val kind = mention?.kind
    val query = mention?.query.orEmpty()
    val remote by produceState(emptyList<Suggestion>(), kind, query) {
        value = emptyList()
        if (kind == null || query.isEmpty()) return@produceState
        delay(TYPING_DEBOUNCE_MS)
        value = when (kind) {
            MentionKind.Subreddit -> quietly { submit.autocompleteSubreddits(query) }.orEmpty().map { it.toSuggestion() }
            MentionKind.User -> quietly { submit.searchUsers(query) }.orEmpty().map { Suggestion(it, null, null) }
        }
    }
    if (kind == null) return null
    val local = if (kind == MentionKind.Subreddit) subscriptions.ranked(query) else emptyList()
    val items = merge(local, remote)
    return if (items.isEmpty()) null else MentionSuggestions(kind, items)
}

/** Suggestions under the subreddit field; empty once [query] is a picked name. */
@Composable
internal fun rememberSubredditSuggestions(
    query: String,
    enabled: Boolean,
    subscriptions: List<Subreddit>,
    submit: SubmitRepository,
): List<Suggestion> {
    val remote by produceState(emptyList<Suggestion>(), query, enabled) {
        value = emptyList()
        if (!enabled || query.isBlank()) return@produceState
        delay(TYPING_DEBOUNCE_MS)
        value = quietly { submit.autocompleteSubreddits(query) }.orEmpty().map { it.toSuggestion() }
    }
    if (!enabled || query.isBlank()) return emptyList()
    return merge(subscriptions.ranked(query), remote)
}

/** The subreddit's flair rules once its name has settled; null while loading (or with no subreddit). */
@Composable
internal fun rememberSubmitOptions(subreddit: String, immediate: Boolean, submit: SubmitRepository): State<SubmitOptions?> =
    produceState<SubmitOptions?>(null, subreddit) {
        value = null
        if (subreddit.isBlank()) return@produceState
        if (!immediate) delay(SUBREDDIT_SETTLE_MS)
        value = quietly { submit.submitOptions(subreddit) } ?: SubmitOptions.None
    }

private fun List<Subreddit>.ranked(query: String): List<Suggestion> {
    val byName = associateBy { it.name }
    return Mentions.rank(map { it.name }, query, MAX_SUGGESTIONS).mapNotNull { byName[it]?.toSuggestion() }
}

private fun merge(first: List<Suggestion>, second: List<Suggestion>): List<Suggestion> =
    (first + second).distinctBy { it.name.lowercase() }.take(MAX_SUGGESTIONS)

private fun Subreddit.toSuggestion() = Suggestion(
    name = name,
    detail = subscribers.takeIf { it > 0 }?.let { "${compactCount(it.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())} members" },
    iconUrl = iconUrl,
)

internal suspend fun <T> quietly(block: suspend () -> T): T? = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    null
}
