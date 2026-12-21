package com.jassycliq.orbit.feature.composer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.jassycliq.orbit.core.model.MarkdownFormatter
import com.jassycliq.orbit.core.model.PostKind
import com.jassycliq.orbit.core.model.PostSubmission
import com.jassycliq.orbit.core.model.TextSelection
import com.jassycliq.orbit.data.reddit.RedditRepository
import com.jassycliq.orbit.feature.composer.screen.ComposerScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@AssistedInject
class ComposerPresenter(
    @Assisted private val screen: ComposerScreen,
    @Assisted private val navigator: Navigator,
    private val reddit: RedditRepository,
) : Presenter<ComposerState> {

    @CircuitInject(ComposerScreen::class, AppScope::class)
    @AssistedFactory
    fun interface Factory {
        fun create(screen: ComposerScreen, navigator: Navigator): ComposerPresenter
    }

    @Composable
    override fun present(): ComposerState {
        val scope = rememberCoroutineScope()
        val mode = screen.mode
        val initialBody = (mode as? ComposerScreen.Edit)?.original.orEmpty()
        var body by rememberSaveable(stateSaver = TextFieldValue.Saver) {
            mutableStateOf(TextFieldValue(initialBody, TextRange(initialBody.length)))
        }
        var subreddit by rememberSaveable { mutableStateOf((mode as? ComposerScreen.NewPost)?.subreddit.orEmpty()) }
        var title by rememberSaveable { mutableStateOf("") }
        var url by rememberSaveable { mutableStateOf("") }
        var kind by rememberSaveable { mutableStateOf(PostKind.Text) }
        var nsfw by rememberSaveable { mutableStateOf(false) }
        var spoiler by rememberSaveable { mutableStateOf(false) }
        var showPreview by rememberSaveable { mutableStateOf(false) }
        var submitting by rememberSaveable { mutableStateOf(false) }
        var error by rememberSaveable { mutableStateOf<String?>(null) }
        var confirmDiscard by rememberSaveable { mutableStateOf(false) }

        val submission = (mode as? ComposerScreen.NewPost)?.let {
            PostSubmission(subreddit, title, kind, body = body.text, url = url, isNsfw = nsfw, isSpoiler = spoiler)
        }
        val canSubmit = !submitting && when (mode) {
            is ComposerScreen.NewPost -> submission?.problem == null
            is ComposerScreen.Reply -> body.text.isNotBlank()
            is ComposerScreen.Edit -> body.text.isNotBlank() && body.text != mode.original
        }
        val hasDraft = when (mode) {
            is ComposerScreen.Edit -> body.text != mode.original
            else -> body.text.isNotBlank() || title.isNotBlank() || url.isNotBlank()
        }

        fun submit() {
            if (!canSubmit) return
            submitting = true
            error = null
            scope.launch {
                try {
                    val result: ComposerScreen.Result = when (mode) {
                        is ComposerScreen.Reply -> {
                            val comment = reddit.reply(mode.parentFullname, body.text)
                            ComposerScreen.Replied(mode.parentFullname, comment.id, comment.author, comment.body, comment.createdUtcSeconds)
                        }
                        is ComposerScreen.Edit -> ComposerScreen.Edited(mode.fullname, reddit.editText(mode.fullname, body.text))
                        is ComposerScreen.NewPost -> {
                            val sub = PostSubmission.normalizeSubreddit(subreddit)
                            ComposerScreen.Submitted(reddit.submitPost(submission!!), sub)
                        }
                    }
                    navigator.pop(result)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    error = e.message ?: "Reddit couldn't take that right now."
                } finally {
                    submitting = false
                }
            }
        }

        return ComposerState(
            mode = mode,
            title = when (mode) {
                is ComposerScreen.Reply -> "Reply to ${mode.parentAuthor}"
                is ComposerScreen.Edit -> if (mode.fullname.startsWith("t3_")) "Edit post" else "Edit comment"
                is ComposerScreen.NewPost -> "New post"
            },
            submitLabel = when (mode) {
                is ComposerScreen.Reply -> "Reply"
                is ComposerScreen.Edit -> "Save"
                is ComposerScreen.NewPost -> "Post"
            },
            body = body,
            post = submission?.let {
                PostFields(subreddit, title, kind, url, nsfw, spoiler, problem = it.problem.takeIf { hasDraft })
            },
            showPreview = showPreview,
            isSubmitting = submitting,
            canSubmit = canSubmit,
            error = error,
            confirmDiscard = confirmDiscard,
        ) { event ->
            when (event) {
                is ComposerEvent.BodyChanged -> body = event.value
                is ComposerEvent.Format -> {
                    val start = minOf(body.selection.start, body.selection.end)
                    val end = maxOf(body.selection.start, body.selection.end)
                    val result = MarkdownFormatter.apply(event.action, TextSelection(body.text, start, end))
                    body = TextFieldValue(result.text, TextRange(result.selectionStart, result.selectionEnd))
                    showPreview = false
                }
                is ComposerEvent.SubredditChanged -> subreddit = event.value
                is ComposerEvent.TitleChanged -> title = event.value.replace('\n', ' ').take(PostSubmission.MAX_TITLE)
                is ComposerEvent.UrlChanged -> url = event.value.trim()
                is ComposerEvent.KindChanged -> kind = event.kind
                ComposerEvent.ToggleNsfw -> nsfw = !nsfw
                ComposerEvent.ToggleSpoiler -> spoiler = !spoiler
                is ComposerEvent.ShowPreview -> showPreview = event.show
                ComposerEvent.Submit -> submit()
                ComposerEvent.DismissError -> error = null
                ComposerEvent.Close -> if (hasDraft && !submitting) confirmDiscard = true else navigator.pop()
                ComposerEvent.ConfirmDiscard -> {
                    confirmDiscard = false
                    navigator.pop()
                }
                ComposerEvent.KeepEditing -> confirmDiscard = false
            }
        }
    }
}
