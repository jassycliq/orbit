package com.jassycliq.orbit.feature.post

import com.jassycliq.orbit.core.designsystem.components.FlairPicker
import com.jassycliq.orbit.core.model.CommentFind
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentRow
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.data.settings.CommentSettings
import com.slack.circuit.runtime.CircuitUiState

data class PostState(
    val post: Post?,
    val rows: List<CommentRow>,
    /** The loaded comment tree, for Share as Image's parents and replies. */
    val comments: List<CommentNode> = emptyList(),
    val sort: CommentSort,
    val isLoading: Boolean,
    val isRefreshing: Boolean,
    val loadingMoreIds: Set<String>,
    val error: String?,
    val message: String?,
    /** Signed-in username, for showing Edit/Delete on your own posts and comments. */
    val username: String?,
    /** A non-Reddit link the UI should hand to the browser. */
    val externalUrl: String?,
    /** Showing one comment's isolated thread (permalink or inbox reply) rather than every comment. */
    val isContextView: Boolean,
    /** The context view starts below the top level, so "Load parent comments" has more to show. */
    val hasMoreParents: Boolean,
    val isLoadingParents: Boolean,
    /** Row of the linked comment in the context view, to land on it. */
    val focusedIndex: Int?,
    /** Every top-level thread with replies is collapsed ("Expand Child Comments" in the menu). */
    val allCollapsed: Boolean,
    /** Comments posted since your last visit (not counting yours). */
    val newCount: Int,
    val commentSettings: CommentSettings,
    /** Key (`ContentRef.key`) of a post or comment just saved: show the "Saved!" toast with its Category button. */
    val savedPrompt: String?,
    /** Key of the saved item whose category is being picked. */
    val categoryPicker: String?,
    /** Set Flair on your own post, while its sheet is open. */
    val flairPicker: FlairPicker? = null,
    val categories: List<String>,
    val categoryOf: Map<String, String>,
    /** Autoplay, media progress and blur options for the header media. */
    val appearance: AppearanceSettings,
    /** What the data source supports; hides sorts and actions it lacks. */
    val capabilities: SourceCapabilities = SourceCapabilities.All,
    /** Find in Comments while its bar is open: the query, the matches and the selected one. */
    val find: CommentFind? = null,
    /** Row of the selected match, to scroll it into view. */
    val findIndex: Int? = null,
    /** Comments the Live sort has added so far; the UI counts the ones you haven't scrolled up to. */
    val liveArrivals: Int = 0,
    /** Comments posted since the thread on screen was loaded, waiting for a tap on their pill. */
    val waitingCount: Int = 0,
    /** Row of the first comment that tap brought in, to scroll it into view once. */
    val arrivedIndex: Int? = null,
    /** False in the media viewer's comments sheet: the header leaves the media out. */
    val showMedia: Boolean = true,
    /** The post's media is being saved; the save rows wait for it. */
    val isSavingMedia: Boolean = false,
    val eventSink: (PostEvent) -> Unit,
) : CircuitUiState {
    fun isMine(author: String): Boolean = username != null && author.equals(username, ignoreCase = true)
}
