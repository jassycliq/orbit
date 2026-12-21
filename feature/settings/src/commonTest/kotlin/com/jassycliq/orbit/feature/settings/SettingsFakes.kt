package com.jassycliq.orbit.feature.settings

import com.jassycliq.orbit.core.model.BlockedUser
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.Friend
import com.jassycliq.orbit.core.model.Page
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.PostSubmission
import com.jassycliq.orbit.core.model.PostWithComments
import com.jassycliq.orbit.core.model.ProfileItem
import com.jassycliq.orbit.core.model.ProfileSection
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.SourceKind
import com.jassycliq.orbit.core.model.SourceSetup
import com.jassycliq.orbit.core.model.SourceStatus
import com.jassycliq.orbit.core.model.Subreddit
import com.jassycliq.orbit.core.model.TimeRange
import com.jassycliq.orbit.core.model.UserProfile
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.data.applock.AppLock
import com.jassycliq.orbit.data.applock.AppLockSettings
import com.jassycliq.orbit.data.applock.LockAvailability
import com.jassycliq.orbit.data.applock.LockDelay
import com.jassycliq.orbit.data.applock.LockState
import com.jassycliq.orbit.data.applock.UnlockPrompt
import com.jassycliq.orbit.data.applock.UnlockResult
import com.jassycliq.orbit.data.source.ContentRepository
import kotlinx.coroutines.flow.MutableStateFlow

/** An app lock whose prompt answers [result]. */
internal class FakeAppLock(
    var availability: LockAvailability = LockAvailability.Available,
    var result: UnlockResult = UnlockResult.Unlocked,
) : AppLock {
    override val settings = MutableStateFlow(AppLockSettings())
    override val state = MutableStateFlow(LockState.Unlocked)
    val prompts = mutableListOf<UnlockPrompt>()

    override fun availability() = availability

    override suspend fun unlock(prompt: UnlockPrompt): UnlockResult {
        prompts += prompt
        return result
    }

    override suspend fun setEnabled(enabled: Boolean, prompt: UnlockPrompt): UnlockResult {
        prompts += prompt
        if (result == UnlockResult.Unlocked) settings.value = settings.value.copy(enabled = enabled)
        return result
    }

    override suspend fun setRequireAfter(delay: LockDelay) {
        settings.value = settings.value.copy(requireAfter = delay)
    }

    override fun expectShortTrip() = Unit
}

/** Only what Settings uses: capabilities and the block list. Everything else is unused here. */
internal class FakeContent(var blocked: List<BlockedUser> = emptyList()) : ContentRepository {
    val unblocked = mutableListOf<String>()
    var failUnblock = false
    override val status = MutableStateFlow(SourceStatus(SourceKind.Reddit, SourceSetup.Ready))
    override val capabilities = MutableStateFlow(SourceCapabilities.All)

    override suspend fun blockedUsers(): List<BlockedUser> = blocked

    override suspend fun setBlocked(username: String, blocked: Boolean) {
        if (failUnblock) error("Reddit said no")
        unblocked += username
    }

    private fun unused(): Nothing = error("Not used by Settings")
    override suspend fun feed(community: String?, sort: FeedSort, time: TimeRange?, after: String?): Page<Post> = unused()
    override suspend fun postWithComments(postId: String, sort: CommentSort, commentId: String?, context: Int): PostWithComments = unused()
    override fun userWebUrl(username: String): String = unused()
    override suspend fun resolveShareLink(url: String): String = unused()
    override suspend fun moreComments(postId: String, more: CommentNode.More, sort: CommentSort): List<CommentNode> = unused()
    override suspend fun vote(target: ContentRef, direction: VoteDirection) = unused()
    override suspend fun setSaved(target: ContentRef, saved: Boolean) = unused()
    override suspend fun report(target: ContentRef, reason: String) = unused()
    override suspend fun setHidden(target: ContentRef.Post, hidden: Boolean) = unused()
    override suspend fun user(username: String): UserProfile = unused()
    override suspend fun userListing(username: String, section: ProfileSection, sort: ProfileSort, time: TimeRange?, after: String?): Page<ProfileItem> = unused()
    override suspend fun postsByIds(ids: List<String>): List<Post> = unused()
    override suspend fun setFollowing(username: String, following: Boolean) = unused()
    override suspend fun setFriend(username: String, friend: Boolean) = unused()
    override suspend fun friends(): List<Friend> = unused()
    override suspend fun searchCommunities(query: String): List<Subreddit> = unused()
    override suspend fun subscriptions(): List<Subreddit> = unused()
    override suspend fun reply(parent: ContentRef, markdown: String): CommentNode.Comment = unused()
    override suspend fun editText(target: ContentRef, markdown: String): String = unused()
    override suspend fun delete(target: ContentRef) = unused()
    override suspend fun submitPost(submission: PostSubmission): String = unused()
}
