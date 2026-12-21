package com.jassycliq.orbit.feature.composer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.jassycliq.orbit.core.designsystem.resources.action_crosspost
import com.jassycliq.orbit.core.designsystem.resources.action_reply
import com.jassycliq.orbit.core.designsystem.resources.action_save
import com.jassycliq.orbit.core.model.ContentRef
import com.jassycliq.orbit.core.model.MarkdownFormatter
import com.jassycliq.orbit.core.model.Mentions
import com.jassycliq.orbit.core.model.PickedImage
import com.jassycliq.orbit.core.model.PostFlair
import com.jassycliq.orbit.core.model.PostKind
import com.jassycliq.orbit.core.model.PostSubmission
import com.jassycliq.orbit.core.model.TextSelection
import com.jassycliq.orbit.data.imgur.ImageUploader
import com.jassycliq.orbit.data.source.ContentRepository
import com.jassycliq.orbit.data.source.SubmitRepository
import com.jassycliq.orbit.feature.composer.resources.Res
import com.jassycliq.orbit.feature.composer.resources.composer_edit_comment
import com.jassycliq.orbit.feature.composer.resources.composer_edit_post
import com.jassycliq.orbit.feature.composer.resources.composer_image_link_label
import com.jassycliq.orbit.feature.composer.resources.composer_image_upload_failed
import com.jassycliq.orbit.feature.composer.resources.composer_new_post
import com.jassycliq.orbit.feature.composer.resources.composer_post
import com.jassycliq.orbit.feature.composer.resources.composer_reddit_refused
import com.jassycliq.orbit.feature.composer.resources.composer_reply_to
import com.jassycliq.orbit.feature.composer.resources.composer_uploading_image
import com.jassycliq.orbit.feature.composer.screen.ComposerScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes

@AssistedInject
class ComposerPresenter(
    @Assisted private val screen: ComposerScreen,
    @Assisted private val navigator: Navigator,
    private val source: ContentRepository,
    private val submitLookups: SubmitRepository,
    private val uploader: ImageUploader,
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
        val crosspost = mode as? ComposerScreen.Crosspost
        val isPost = mode is ComposerScreen.NewPost || crosspost != null
        val initialBody = (mode as? ComposerScreen.Edit)?.original.orEmpty()
        val initialSubreddit = (mode as? ComposerScreen.NewPost)?.subreddit.orEmpty()
        var body by rememberSaveable(stateSaver = TextFieldValue.Saver) {
            mutableStateOf(TextFieldValue(initialBody, TextRange(initialBody.length)))
        }
        var subreddit by rememberSaveable { mutableStateOf(initialSubreddit) }
        // The name last picked from suggestions (or passed in), so its suggestions don't reappear.
        var pickedSubreddit by rememberSaveable { mutableStateOf(PostSubmission.normalizeSubreddit(initialSubreddit)) }
        var title by rememberSaveable { mutableStateOf(crosspost?.title.orEmpty()) }
        var url by rememberSaveable { mutableStateOf("") }
        var kind by rememberSaveable { mutableStateOf(if (crosspost != null) PostKind.Crosspost else PostKind.Text) }
        var nsfw by rememberSaveable { mutableStateOf(crosspost?.isNsfw ?: false) }
        var spoiler by rememberSaveable { mutableStateOf(false) }
        var flairId by rememberSaveable { mutableStateOf<String?>(null) }
        var flairText by rememberSaveable { mutableStateOf("") }
        var showPreview by rememberSaveable { mutableStateOf(false) }
        var submitting by rememberSaveable { mutableStateOf(false) }
        var error by rememberSaveable { mutableStateOf<String?>(null) }
        var confirmDiscard by rememberSaveable { mutableStateOf(false) }

        // Image post: the picked bytes aren't saveable, but the uploaded link is.
        var pickedImage by remember { mutableStateOf<PickedImage?>(null) }
        var imageUrl by rememberSaveable { mutableStateOf("") }
        var imageError by remember { mutableStateOf<String?>(null) }
        var imageJob by remember { mutableStateOf<Job?>(null) }
        var photoUploading by remember { mutableStateOf(false) }
        var uploadError by remember { mutableStateOf<String?>(null) }

        val sr = PostSubmission.normalizeSubreddit(subreddit)
        val mention = if (body.selection.collapsed && !showPreview && !submitting) Mentions.find(body.text, body.selection.end) else null
        val subredditQueryActive = isPost && !submitting && sr != pickedSubreddit
        val subscriptions by rememberSubscriptions(source, needed = mention != null || subredditQueryActive)
        val mentions = rememberMentionSuggestions(mention, subscriptions, submitLookups)
        val subredditSuggestions = rememberSubredditSuggestions(sr, subredditQueryActive, subscriptions, submitLookups)
        val submitOptions by rememberSubmitOptions(if (isPost) sr else "", immediate = sr == pickedSubreddit, submitLookups)

        val flair = flairId?.let { PostFlair(it, flairText) }
        val imageUploading = imageJob?.isActive == true
        val submission = if (isPost) {
            PostSubmission(
                subreddit = subreddit,
                title = title,
                kind = kind,
                body = body.text,
                url = url,
                imageUrl = imageUrl,
                crosspostOf = crosspost?.postId?.let(ContentRef::Post),
                isNsfw = nsfw,
                isSpoiler = spoiler,
                flair = flair,
                isFlairRequired = submitOptions?.isFlairRequired == true,
            )
        } else {
            null
        }
        val problem = when {
            submission == null -> null
            kind == PostKind.Image && imageUploading -> stringResource(Res.string.composer_uploading_image)
            else -> submission.problem?.message(submission)
        }
        val canSubmit = !submitting && !photoUploading && when (mode) {
            is ComposerScreen.NewPost, is ComposerScreen.Crosspost -> problem == null
            is ComposerScreen.Reply -> body.text.isNotBlank()
            is ComposerScreen.Edit -> body.text.isNotBlank() && body.text != mode.original
        }
        val hasDraft = when (mode) {
            is ComposerScreen.Edit -> body.text != mode.original
            is ComposerScreen.Crosspost -> sr.isNotBlank() || title != mode.title
            else -> body.text.isNotBlank() || title.isNotBlank() || url.isNotBlank() || pickedImage != null || imageUrl.isNotBlank()
        }

        fun uploadImage(image: PickedImage) {
            imageJob?.cancel()
            pickedImage = image
            imageUrl = ""
            imageError = null
            imageJob = scope.launch {
                val self = coroutineContext.job
                try {
                    imageUrl = uploader.upload(image)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    imageError = e.message ?: getString(Res.string.composer_image_upload_failed)
                } finally {
                    // A replaced upload finishes after its successor started; leave that one's job alone.
                    if (imageJob === self) imageJob = null
                }
            }
        }

        fun insertPhoto(image: PickedImage) {
            photoUploading = true
            scope.launch {
                try {
                    val link = uploader.upload(image)
                    // Read the body now, not when the upload started: the user may have kept typing.
                    val start = minOf(body.selection.start, body.selection.end)
                    val end = maxOf(body.selection.start, body.selection.end)
                    val label = body.text.substring(start, end).ifBlank { getString(Res.string.composer_image_link_label) }
                    val needsSpace = start > 0 && !body.text[start - 1].isWhitespace()
                    val insert = (if (needsSpace) " " else "") + "[$label]($link)"
                    val text = body.text.substring(0, start) + insert + body.text.substring(end)
                    body = TextFieldValue(text, TextRange(start + insert.length))
                    showPreview = false
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    uploadError = e.message ?: getString(Res.string.composer_image_upload_failed)
                } finally {
                    photoUploading = false
                }
            }
        }

        fun changeSubreddit(value: String) {
            if (PostSubmission.normalizeSubreddit(value) != sr) {
                flairId = null
                flairText = ""
            }
            subreddit = value
        }

        fun submit() {
            if (!canSubmit) return
            submitting = true
            error = null
            scope.launch {
                try {
                    val result: ComposerScreen.Result = when (mode) {
                        is ComposerScreen.Reply -> {
                            val comment = source.reply(refOf(mode.parentKey), body.text)
                            ComposerScreen.Replied(mode.parentKey, comment.id, comment.author, comment.body, comment.createdUtcSeconds)
                        }
                        is ComposerScreen.Edit -> ComposerScreen.Edited(mode.key, source.editText(refOf(mode.key), body.text))
                        is ComposerScreen.NewPost, is ComposerScreen.Crosspost ->
                            ComposerScreen.Submitted(source.submitPost(submission!!), sr)
                    }
                    navigator.pop(result)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    error = e.message ?: getString(Res.string.composer_reddit_refused)
                } finally {
                    submitting = false
                }
            }
        }

        return ComposerState(
            mode = mode,
            title = when (mode) {
                is ComposerScreen.Reply -> stringResource(Res.string.composer_reply_to, mode.parentAuthor)
                is ComposerScreen.Edit -> stringResource(if (ContentRef.parse(mode.key) is ContentRef.Post) Res.string.composer_edit_post else Res.string.composer_edit_comment)
                is ComposerScreen.NewPost -> stringResource(Res.string.composer_new_post)
                is ComposerScreen.Crosspost -> stringResource(DsRes.string.action_crosspost)
            },
            submitLabel = when (mode) {
                is ComposerScreen.Reply -> stringResource(DsRes.string.action_reply)
                is ComposerScreen.Edit -> stringResource(DsRes.string.action_save)
                is ComposerScreen.NewPost, is ComposerScreen.Crosspost -> stringResource(Res.string.composer_post)
            },
            body = body,
            hasBody = !isPost || kind == PostKind.Text,
            post = submission?.let {
                PostFields(
                    subreddit = subreddit,
                    subredditSuggestions = subredditSuggestions,
                    title = title,
                    kind = kind,
                    url = url,
                    image = imageAttachment(pickedImage, imageUrl, imageError, imageUploading),
                    crosspost = crosspost,
                    isNsfw = nsfw,
                    isSpoiler = spoiler,
                    flair = FlairPicker(
                        templates = submitOptions?.flairs.orEmpty(),
                        selected = flair,
                        isRequired = submitOptions?.isFlairRequired == true,
                        isLoading = sr.isNotBlank() && submitOptions == null,
                    ),
                    problem = problem.takeIf { hasDraft },
                )
            },
            showPreview = showPreview,
            isSubmitting = submitting,
            canSubmit = canSubmit,
            error = error,
            confirmDiscard = confirmDiscard,
            guardsBack = hasDraft && !submitting,
            mentions = mentions,
            isUploadingPhoto = photoUploading,
            uploadError = uploadError,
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
                is ComposerEvent.SubredditChanged -> changeSubreddit(event.value)
                is ComposerEvent.PickSubreddit -> {
                    changeSubreddit(event.name)
                    pickedSubreddit = event.name
                }
                is ComposerEvent.CompleteMention -> mention?.let {
                    val result = Mentions.complete(body.text, it, event.name)
                    body = TextFieldValue(result.text, TextRange(result.selectionStart))
                }
                is ComposerEvent.TitleChanged -> title = event.value.replace('\n', ' ').take(PostSubmission.MAX_TITLE)
                is ComposerEvent.UrlChanged -> url = event.value.trim()
                is ComposerEvent.KindChanged -> if (crosspost == null) kind = event.kind
                ComposerEvent.ToggleNsfw -> nsfw = !nsfw
                ComposerEvent.ToggleSpoiler -> spoiler = !spoiler
                is ComposerEvent.SelectFlair -> {
                    flairId = event.flair?.templateId
                    flairText = event.flair?.text.orEmpty()
                }
                is ComposerEvent.ImagePicked -> uploadImage(event.image)
                ComposerEvent.RetryImageUpload -> pickedImage?.let(::uploadImage)
                ComposerEvent.RemoveImage -> {
                    imageJob?.cancel()
                    pickedImage = null
                    imageUrl = ""
                    imageError = null
                }
                is ComposerEvent.InsertPhoto -> insertPhoto(event.image)
                ComposerEvent.DismissUploadError -> uploadError = null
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

    private fun imageAttachment(picked: PickedImage?, url: String, error: String?, uploading: Boolean): ImageAttachment? {
        val preview: Any = picked?.bytes ?: url.ifBlank { return null }
        val label = picked?.let { "${it.fileName} · ${it.sizeLabel}" } ?: url.substringAfterLast('/')
        val status = when {
            uploading -> UploadStatus.Uploading
            error != null -> UploadStatus.Failed(error)
            url.isNotBlank() -> UploadStatus.Uploaded(url)
            else -> UploadStatus.Uploading
        }
        return ImageAttachment(preview, label, status)
    }
}

private fun refOf(key: String): ContentRef = requireNotNull(ContentRef.parse(key)) { "Not a content key: $key" }
