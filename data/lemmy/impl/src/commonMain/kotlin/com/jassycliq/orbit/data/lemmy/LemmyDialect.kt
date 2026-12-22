package com.jassycliq.orbit.data.lemmy

import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.SearchSort
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.data.auth.AuthRepository
import com.jassycliq.orbit.data.source.ActiveUserScope
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.data.source.InboxRepository
import com.jassycliq.orbit.data.source.SourceKey
import com.jassycliq.orbit.data.source.SourceSessionScope
import com.jassycliq.orbit.data.source.SubmitRepository
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.binding

/**
 * Which Lemmy-family API a session talks to. PieFed's `/api/alpha` copies Lemmy's v3 routes, views and ids,
 * so one implementation serves both; this holds the few places where PieFed renamed or reshaped something.
 * Responses are read tolerantly in [LemmyJson] (PieFed's `title`/`user_name`/`body` beside Lemmy's `name`/
 * `content`), so only requests and capabilities differ here.
 */
internal enum class LemmyDialect(
    val kind: SourceKind,
    /** The API's root under the instance. */
    val apiPath: String,
    /** The service's name in errors and the "pick an instance" state. */
    val serviceName: String,
    /** Request field that carries a comment's markdown. */
    val commentTextField: String,
    /** Request field that carries a new post's title. */
    val postTitleField: String,
    /** `/user/login`'s field for the account name. */
    val loginNameField: String,
    /** Where mentions are listed, and the list's key in the answer. */
    val mentionsPath: String,
    val mentionsKey: String,
) {
    Lemmy(
        kind = SourceKind.Lemmy,
        apiPath = "/api/v3",
        serviceName = "Lemmy",
        commentTextField = "content",
        postTitleField = "name",
        loginNameField = "username_or_email",
        mentionsPath = "/user/mention",
        mentionsKey = "mentions",
    ),

    /** PieFed (1.x, API "alpha"): mentions come back as comment replies and are marked read like them. */
    PieFed(
        kind = SourceKind.PieFed,
        apiPath = "/api/alpha",
        serviceName = "PieFed",
        commentTextField = "body",
        postTitleField = "title",
        loginNameField = "username",
        mentionsPath = "/user/mentions",
        mentionsKey = "replies",
    ),
    ;

    /**
     * Lemmy 0.19's post lists hand back an opaque `page_cursor`; PieFed's `next_page` is the next page's number,
     * sent back as `page`.
     */
    val pagesByCursor: Boolean get() = this == Lemmy

    /** Lemmy hides many posts per call (`post_ids`); PieFed hides one (`post_id`). */
    val hidesInBatches: Boolean get() = this == Lemmy

    /** PieFed lists mentions as comment replies, so they're marked read through `/comment/mark_as_read`. */
    val mentionsAreReplies: Boolean get() = this == PieFed

    /** What Orbit offers here before the instance's own settings (downvotes) are known. */
    val capabilities: SourceCapabilities
        get() = when (this) {
            Lemmy -> LemmyCapabilities
            // PieFed's post and profile listings have no Controversial sort; its search ranks by relevance but
            // can't order by comment count.
            PieFed -> LemmyCapabilities.copy(
                feedSorts = LemmyCapabilities.feedSorts - FeedSort.Controversial,
                profileSorts = LemmyCapabilities.profileSorts - ProfileSort.Controversial,
                searchSorts = listOf(SearchSort.Relevance, SearchSort.Top, SearchSort.Hot, SearchSort.New),
            )
        }

    companion object {
        fun of(kind: SourceKind): LemmyDialect =
            entries.firstOrNull { it.kind == kind } ?: error("$kind isn't served by the Lemmy-family source")
    }
}

/*
 * The source maps' entries for both kinds. Each is the account's (sign-in: the session's) one Lemmy implementation, which takes its
 * dialect from the session ([LemmyHttp.dialect]), so Lemmy and PieFed share every line of client code.
 * The maps hold providers, so only the session's own kind is ever built.
 */

@ContributesIntoMap(ActiveUserScope::class, binding = binding<ContentRepository>())
@SourceKey(SourceKind.Lemmy)
internal class LemmyContentEntry(impl: LemmyContentRepository) : ContentRepository by impl

@ContributesIntoMap(ActiveUserScope::class, binding = binding<ContentRepository>())
@SourceKey(SourceKind.PieFed)
internal class PieFedContentEntry(impl: LemmyContentRepository) : ContentRepository by impl

@ContributesIntoMap(ActiveUserScope::class, binding = binding<InboxRepository>())
@SourceKey(SourceKind.Lemmy)
internal class LemmyInboxEntry(impl: LemmyInboxRepository) : InboxRepository by impl

@ContributesIntoMap(ActiveUserScope::class, binding = binding<InboxRepository>())
@SourceKey(SourceKind.PieFed)
internal class PieFedInboxEntry(impl: LemmyInboxRepository) : InboxRepository by impl

@ContributesIntoMap(ActiveUserScope::class, binding = binding<SubmitRepository>())
@SourceKey(SourceKind.Lemmy)
internal class LemmySubmitEntry(impl: LemmySubmitRepository) : SubmitRepository by impl

@ContributesIntoMap(ActiveUserScope::class, binding = binding<SubmitRepository>())
@SourceKey(SourceKind.PieFed)
internal class PieFedSubmitEntry(impl: LemmySubmitRepository) : SubmitRepository by impl

@ContributesIntoMap(SourceSessionScope::class, binding = binding<AuthRepository>())
@SourceKey(SourceKind.Lemmy)
internal class LemmyAuthEntry(impl: LemmyAuthRepository) : AuthRepository by impl

@ContributesIntoMap(SourceSessionScope::class, binding = binding<AuthRepository>())
@SourceKey(SourceKind.PieFed)
internal class PieFedAuthEntry(impl: LemmyAuthRepository) : AuthRepository by impl
