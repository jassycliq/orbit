package com.jassycliq.orbit.feature.post

import com.jassycliq.orbit.core.designsystem.components.swipeActionOf
import com.jassycliq.orbit.core.model.SwipeCommand
import com.jassycliq.orbit.core.model.SwipeList
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import com.jassycliq.orbit.core.designsystem.components.OrbitTextField
import com.jassycliq.orbit.core.designsystem.components.OrbitTextFieldStyle
import com.jassycliq.orbit.core.model.CollapseTapTarget
import com.jassycliq.orbit.core.model.CommentFind
import com.jassycliq.orbit.feature.post.resources.find_close
import com.jassycliq.orbit.feature.post.resources.find_count
import com.jassycliq.orbit.feature.post.resources.find_in_comments
import com.jassycliq.orbit.feature.post.resources.find_in_comments_hint
import com.jassycliq.orbit.feature.post.resources.find_next
import com.jassycliq.orbit.feature.post.resources.find_no_matches
import com.jassycliq.orbit.feature.post.resources.find_previous
import com.jassycliq.orbit.feature.post.resources.live_new_comments
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.semantics.Role
import com.jassycliq.orbit.core.designsystem.components.OrbitTagChip
import com.jassycliq.orbit.core.designsystem.components.ShareContent
import com.jassycliq.orbit.core.designsystem.components.shareContent
import com.jassycliq.orbit.core.designsystem.resources.action_author
import com.jassycliq.orbit.core.designsystem.resources.action_report
import com.jassycliq.orbit.core.designsystem.resources.action_select_text
import com.jassycliq.orbit.core.designsystem.resources.action_share
import com.jassycliq.orbit.core.designsystem.resources.action_share_as_image
import com.jassycliq.orbit.feature.post.resources.parent_comment
import com.jassycliq.orbit.feature.post.resources.view_all_replies
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.designsystem.components.LinkReach
import com.jassycliq.orbit.core.designsystem.components.OrbitTextLink
import com.jassycliq.orbit.core.designsystem.components.ActionSheet
import com.jassycliq.orbit.core.designsystem.components.ActionSheetButton
import com.jassycliq.orbit.core.designsystem.components.ContentStatsRow
import com.jassycliq.orbit.core.designsystem.components.OwnPostAction
import com.jassycliq.orbit.core.designsystem.components.ownPostActions
import com.jassycliq.orbit.core.designsystem.components.stats
import com.jassycliq.orbit.core.designsystem.components.LocalClickThrottleWindow
import com.jassycliq.orbit.core.designsystem.components.MarkdownText
import com.jassycliq.orbit.core.designsystem.components.OrbitBadgedBox
import com.jassycliq.orbit.core.designsystem.components.OrbitDivider
import com.jassycliq.orbit.core.designsystem.components.OrbitDividerStyle
import com.jassycliq.orbit.core.designsystem.components.OrbitFilledTonalButton
import com.jassycliq.orbit.core.designsystem.components.OrbitIconButton
import com.jassycliq.orbit.core.designsystem.components.OrbitTextButton
import com.jassycliq.orbit.core.designsystem.components.PeekableMedia
import com.jassycliq.orbit.core.designsystem.components.RemoteImage
import com.jassycliq.orbit.core.designsystem.components.FlightFit
import com.jassycliq.orbit.core.designsystem.components.LocalSharedElementSources
import com.jassycliq.orbit.core.designsystem.components.OrbitAdaptiveRow
import com.jassycliq.orbit.core.designsystem.components.OrbitMetaLine
import com.jassycliq.orbit.core.designsystem.components.OrbitMetaText
import com.jassycliq.orbit.core.designsystem.components.SheetAction
import com.jassycliq.orbit.core.designsystem.components.SwipeAction
import com.jassycliq.orbit.core.designsystem.components.SwipeActions
import com.jassycliq.orbit.core.designsystem.components.VoteControls
import com.jassycliq.orbit.core.designsystem.components.icon
import com.jassycliq.orbit.core.designsystem.components.label
import com.jassycliq.orbit.core.designsystem.components.orbitSharedBounds
import com.jassycliq.orbit.core.designsystem.components.orbitSharedElement
import com.jassycliq.orbit.core.designsystem.components.throttledClickable
import com.jassycliq.orbit.core.designsystem.components.throttledCombinedClickable
import com.jassycliq.orbit.core.designsystem.components.tint
import com.jassycliq.orbit.core.designsystem.resources.Res as DsRes
import com.jassycliq.orbit.core.designsystem.resources.action_collapse_thread
import com.jassycliq.orbit.core.designsystem.resources.action_crosspost
import com.jassycliq.orbit.core.designsystem.resources.action_delete
import com.jassycliq.orbit.core.designsystem.resources.action_downvote
import com.jassycliq.orbit.core.designsystem.resources.action_edit
import com.jassycliq.orbit.core.designsystem.resources.action_go_to_subreddit
import com.jassycliq.orbit.core.designsystem.resources.action_more
import com.jassycliq.orbit.core.designsystem.resources.action_open_in_browser
import com.jassycliq.orbit.core.designsystem.resources.action_reply
import com.jassycliq.orbit.core.designsystem.resources.action_save
import com.jassycliq.orbit.core.designsystem.resources.action_undo_downvote
import com.jassycliq.orbit.core.designsystem.resources.action_undo_upvote
import com.jassycliq.orbit.core.designsystem.resources.action_unsave
import com.jassycliq.orbit.core.designsystem.resources.action_upvote
import com.jassycliq.orbit.core.designsystem.resources.saved
import com.jassycliq.orbit.core.designsystem.theme.Dimens
import com.jassycliq.orbit.core.designsystem.theme.OrbitColors
import com.jassycliq.orbit.core.designsystem.theme.OrbitCrossfade
import com.jassycliq.orbit.core.designsystem.theme.OrbitPopVisibility
import com.jassycliq.orbit.core.designsystem.theme.pressScale
import com.jassycliq.orbit.core.media.InlineTurns
import com.jassycliq.orbit.core.media.InlineVideo
import com.jassycliq.orbit.core.media.LinkedMediaStyle
import com.jassycliq.orbit.core.media.LinkedMediaTile
import com.jassycliq.orbit.core.media.rememberInlineTurns
import com.jassycliq.orbit.core.designsystem.components.LinkedMediaSlot
import com.jassycliq.orbit.core.model.MdBlock
import com.jassycliq.orbit.core.navigation.LinkedMediaKey
import com.jassycliq.orbit.core.media.MediaHoldSheet
import com.jassycliq.orbit.core.media.PreloadVideo
import com.jassycliq.orbit.core.media.postMediaActions
import com.jassycliq.orbit.core.model.MediaHost
import com.jassycliq.orbit.core.model.albumLink
import com.jassycliq.orbit.core.model.mediaLink
import com.jassycliq.orbit.core.model.saveKind
import com.jassycliq.orbit.core.media.toVideoSource
import com.jassycliq.orbit.core.media.videoInFlight
import com.jassycliq.orbit.core.media.warmVideoOnPress
import com.jassycliq.orbit.core.media.inlineVideoSupported
import com.jassycliq.orbit.core.media.rememberOnUnmeteredNetwork
import com.jassycliq.orbit.core.model.CommentNode
import com.jassycliq.orbit.core.model.CommentRow
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.Media
import com.jassycliq.orbit.core.model.Post
import com.jassycliq.orbit.core.model.SourceCapabilities
import com.jassycliq.orbit.core.model.SourceFeature
import com.jassycliq.orbit.core.model.VoteDirection
import com.jassycliq.orbit.core.model.compactCount
import com.jassycliq.orbit.core.model.playsInline
import com.jassycliq.orbit.core.model.posterlessStill
import com.jassycliq.orbit.core.model.previewImageUrl
import com.jassycliq.orbit.core.model.relativeAge
import com.jassycliq.orbit.core.navigation.PostMediaKey
import com.jassycliq.orbit.core.navigation.PostPart
import com.jassycliq.orbit.core.navigation.PostPartKey
import com.jassycliq.orbit.core.navigation.SubredditNameKey
import com.jassycliq.orbit.core.navigation.UserNameKey
import com.jassycliq.orbit.data.settings.AppearanceSettings
import com.jassycliq.orbit.feature.post.resources.Res
import com.jassycliq.orbit.feature.post.resources.collapse_child_comments
import com.jassycliq.orbit.feature.post.resources.collapse_to_top
import com.jassycliq.orbit.feature.post.resources.expand_child_comments
import com.jassycliq.orbit.feature.post.resources.post_continue_thread
import com.jassycliq.orbit.feature.post.resources.post_load_more
import com.jassycliq.orbit.feature.post.resources.post_load_parents
import com.jassycliq.orbit.feature.post.resources.post_next_comment
import com.jassycliq.orbit.feature.post.resources.post_previous_comment
import com.jassycliq.orbit.feature.post.resources.post_view_all_comments
import com.jassycliq.orbit.feature.post.resources.sort_comments_by
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.ExperimentalTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalTime::class)
@Composable
fun PostHeader(
    post: Post,
    isMine: Boolean,
    allCollapsed: Boolean,
    appearance: AppearanceSettings,
    mediaStyle: LinkedMediaStyle,
    onEvent: (PostEvent) -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier,
    capabilities: SourceCapabilities = SourceCapabilities.All,
    onFollowUp: (PostFollowUp) -> Unit = {},
    isSavingMedia: Boolean = false,
) {
    val uriHandler = LocalUriHandler.current
    val now = Clock.System.now().epochSeconds
    Column(modifier.padding(Dimens.pagePadding), verticalArrangement = Arrangement.spacedBy(Dimens.space12)) {
        // Beside a list, the parts of the row that opened the post land here, each on its twin (PostPart).
        Text(
            post.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.orbitSharedBounds(PostPartKey(post.id, PostPart.Title)),
        )
        // Each link has its own 48dp slot (AUDIT T1). The row moves left by a slot's inner padding so the
        // r/ text still lines up with the title. The names show whole here, on as many lines as that takes.
        val stats = post.stats(scoreVisible = SourceFeature.Scores in capabilities)
        // The r/ and u/ links fly into the title of the feed or profile they open.
        val source = "post:${post.id}"
        val sources = LocalSharedElementSources.current
        OrbitMetaLine(Modifier.offset(x = -Dimens.space8), spacing = 0.dp) {
            item {
                OrbitTextLink(
                    text = "r/${post.subreddit}",
                    reach = LinkReach.Slot,
                    style = MaterialTheme.typography.labelLarge,
                    textModifier = Modifier.orbitSharedBounds(PostPartKey(post.id, PostPart.Community)).orbitSharedBounds(SubredditNameKey(post.subreddit), source = source),
                    onClick = {
                        sources.claim(SubredditNameKey(post.subreddit), source)
                        onEvent(PostEvent.OpenSubreddit(post.subreddit))
                    },
                )
            }
            item {
                OrbitTextLink(
                    text = "u/${post.author}",
                    reach = LinkReach.Slot,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textModifier = Modifier.orbitSharedBounds(PostPartKey(post.id, PostPart.Author)).orbitSharedBounds(UserNameKey(post.author), source = source),
                    onClick = {
                        sources.claim(UserNameKey(post.author), source)
                        onEvent(PostEvent.OpenUser(post.author))
                    },
                )
            }
            // Padded like the links' slots, so the gaps match and a wrapped line starts under the title too.
            item {
                Text(
                    relativeAge(post.createdUtcSeconds, now),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = Dimens.space8).orbitSharedBounds(PostPartKey(post.id, PostPart.Age)),
                )
            }
            // Apollo's edited pencil and % upvoted, tappable for the post's details.
            if (!stats.isPlain) {
                item(content = { ContentStatsRow(stats, now, Modifier.padding(horizontal = Dimens.space8).orbitSharedBounds(PostPartKey(post.id, PostPart.Stats))) })
            }
        }
        when (val media = post.media) {
            Media.None -> Unit
            is Media.Link -> Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().orbitSharedBounds(PostPartKey(post.id, PostPart.Link), MaterialTheme.shapes.large).throttledClickable { uriHandler.openUri(media.url) },
            ) {
                Column(Modifier.padding(Dimens.space12)) {
                    Text(post.domain, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(media.url, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            else -> PostHeaderMedia(post, media, appearance, mediaStyle.turns, onOpen = { onEvent(PostEvent.OpenMedia()) }, onEvent = onEvent)
        }
        if (post.selfText.isNotBlank()) {
            MarkdownText(
                post.selfText,
                style = MaterialTheme.typography.bodyLarge,
                linkedMedia = linkedMediaSlot(post.id, mediaStyle, onEvent, fromSelfText = true),
                onLinkClick = { onEvent(PostEvent.OpenLink(it, fromSelfText = true)) },
                modifier = Modifier.orbitSharedBounds(PostPartKey(post.id, PostPart.Body), fit = FlightFit.Top),
            )
        }
        OrbitAdaptiveRow(
            actions = {
                if (capabilities.canSave) {
                    OrbitIconButton(
                        onClick = { onEvent(PostEvent.ToggleSavePost) },
                        content = { Icon(Icons.Filled.Star, stringResource(if (post.isSaved) DsRes.string.action_unsave else DsRes.string.action_save), tint = if (post.isSaved) OrbitColors.Save else MaterialTheme.colorScheme.onSurfaceVariant) },
                    )
                }
                if (capabilities.canComment) {
                    OrbitIconButton(
                        onClick = { onEvent(PostEvent.Reply(null)) },
                        content = { Icon(Icons.Filled.Edit, stringResource(DsRes.string.action_reply)) },
                    )
                }
                OrbitIconButton(
                    onClick = { onFollowUp(PostFollowUp.Share(post.shareContent(), post.title)) },
                    content = { Icon(Icons.Filled.Share, stringResource(DsRes.string.action_share)) },
                )
                Box(
                    Modifier.orbitSharedBounds(PostPartKey(post.id, PostPart.Menu)),
                    content = { PostHeaderMenu(post, isMine, allCollapsed, isSavingMedia, capabilities, onEvent, onRequestDelete, onFollowUp) },
                )
            },
        ) {
            VoteControls(
                post.score,
                post.vote,
                Modifier.orbitSharedBounds(PostPartKey(post.id, PostPart.Votes), fit = FlightFit.Own),
                canVote = capabilities.canVote,
                canDownvote = capabilities.canDownvote,
                onVote = { onEvent(PostEvent.VotePost(it)) },
            )
        }
    }
}

/**
 * The header's image, album cover or video. A video plays inline, muted and looping (Apollo's header
 * video), when autoplay allows it, and pauses once its midpoint scrolls out of view; tapping opens the
 * viewer, which continues from the same spot. Blurred (NSFW/spoiler) media never autoplays. Holding an
 * image peeks at it; holding a video or GIF opens Apollo's Copy Link / Save / Share menu.
 */
@Composable
private fun PostHeaderMedia(post: Post, media: Media, appearance: AppearanceSettings, turns: InlineTurns, onOpen: () -> Unit, onEvent: (PostEvent) -> Unit) {
    val preview = if (media is Media.Link) null else media.previewImageUrl()
    val blurred = (post.isNsfw && appearance.blurNsfw) || (post.isSpoiler && appearance.blurSpoilers)
    val autoplayAllowed = !blurred && appearance.autoplayMedia.allows(rememberOnUnmeteredNetwork())
    // A video behind a host's page doesn't play here: fetch its start now, so the viewer doesn't begin from nothing.
    if (autoplayAllowed && media is Media.Hosted) PreloadVideo(media)
    val playable = (media is Media.Video && inlineVideoSupported) || (media is Media.Image && media.animated)
    val autoplay = playable && autoplayAllowed
    val aspect = when {
        media is Media.Video && media.width > 0 && media.height > 0 -> (media.width.toFloat() / media.height).coerceIn(0.6f, 2.2f)
        media is Media.Image && media.animated && media.width > 0 && media.height > 0 -> (media.width.toFloat() / media.height).coerceIn(0.6f, 2.2f)
        else -> 16f / 10f
    }
    var inView by remember { mutableStateOf(true) }
    // One video at a time: those in the text and the comments wait while this one plays.
    DisposableEffect(turns, autoplay && inView) {
        turns.isHeld = autoplay && inView
        onDispose { turns.isHeld = false }
    }
    var muted by remember { mutableStateOf(true) }
    var holdMenu by remember { mutableStateOf(false) }
    val video = media.playsInline() || (media is Media.Hosted && media.host != MediaHost.ImgurAlbum)
    val holdLink = media.mediaLink()
    val holdKind = media.saveKind()
    if (holdMenu && holdLink != null && holdKind != null) {
        MediaHoldSheet(
            link = holdLink,
            kind = holdKind,
            onSave = { onEvent(PostEvent.SaveMedia) },
            onCopied = { onEvent(PostEvent.Copied) },
            onDismiss = { holdMenu = false },
        )
    }
    PeekableMedia(
        peekUrl = preview.takeIf { !video },
        onOpen = onOpen,
        onHold = if (video && holdLink != null) { { holdMenu = true } } else null,
        modifier = Modifier.warmVideoOnPress(media.takeIf { !blurred }),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 480.dp)
                .aspectRatio(aspect)
                .clip(MaterialTheme.shapes.large)
                .then(
                    if (autoplay) {
                        // The list clips its children, so the visible height drops below half once the
                        // midpoint passes under the top bar (or off the bottom).
                        Modifier.onGloballyPositioned { coords ->
                            inView = coords.boundsInWindow().height >= coords.size.height / 2f
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            val source = (media as? Media.Video)?.toVideoSource()
            // The poster is the shared element (feed row → here → media viewer); a playing video covers it at
            // rest, and shows the video while it flies (videoInFlight), as the video's surface can't.
            Box(
                Modifier.fillMaxSize().orbitSharedElement(PostMediaKey(post.id, blurred), MaterialTheme.shapes.large),
                content = {
                    RemoteImage(
                        url = preview,
                        still = media.posterlessStill(),
                        contentDescription = post.title,
                        contentScale = ContentScale.Crop,
                        blurred = blurred,
                        modifier = Modifier.fillMaxSize().videoInFlight(media.takeIf { !blurred }),
                    )
                    if (autoplay && media is Media.Image && inView) {
                        // A GIF file plays as an animated image over its still poster while it's in view, and flies with it.
                        RemoteImage(media.url, post.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, animate = true)
                    }
                },
            )
            if (autoplay && source != null) {
                InlineVideo(
                    source = source,
                    muted = muted,
                    onToggleMute = { muted = !muted },
                    showProgress = appearance.showMediaProgress,
                    active = inView,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

/** How the page's self text and comments show the media they link to: under the same settings as the post's own media. */
@Composable
fun rememberLinkedMediaStyle(post: Post, appearance: AppearanceSettings): LinkedMediaStyle {
    val turns = rememberInlineTurns()
    val blurred = (post.isNsfw && appearance.blurNsfw) || (post.isSpoiler && appearance.blurSpoilers)
    val autoplay = appearance.autoplayMedia.allows(rememberOnUnmeteredNetwork())
    return remember(turns, blurred, autoplay, appearance.showMediaProgress) {
        LinkedMediaStyle(blurred, autoplay, appearance.showMediaProgress, turns)
    }
}

/** The media in the text of [ownerId] (a comment, or the post for its self text), each flying to the viewer from its own place. */
private fun linkedMediaSlot(ownerId: String, style: LinkedMediaStyle, onEvent: (PostEvent) -> Unit, fromSelfText: Boolean = false): LinkedMediaSlot {
    val open = { link: MdBlock.LinkedMedia ->
        onEvent(PostEvent.OpenLinkedMedia(link.media, LinkedMediaKey(ownerId, link.index).takeIf { !style.blurred }, fromSelfText))
    }
    return LinkedMediaSlot(
        onOpen = open,
        content = { link ->
            LinkedMediaTile(
                link = link,
                sharedKey = LinkedMediaKey(ownerId, link.index, style.blurred),
                style = style,
                onOpen = { open(link) },
                onSave = { onEvent(PostEvent.SaveLinkedMedia(link.media)) },
                onCopied = { onEvent(PostEvent.Copied) },
            )
        },
    )
}

/**
 * A comment with colored thread rails per depth. Tap collapses the subtree (the row stays as a summary);
 * swipes follow Apollo's comment defaults: right = upvote (long: downvote), left = collapse thread (long: reply).
 */
@OptIn(ExperimentalTime::class, ExperimentalFoundationApi::class)
@Composable
fun CommentItem(
    row: CommentRow,
    comment: CommentNode.Comment,
    onEvent: (PostEvent) -> Unit,
    onLongPress: () -> Unit,
    mediaStyle: LinkedMediaStyle,
    modifier: Modifier = Modifier,
    capabilities: SourceCapabilities = SourceCapabilities.All,
    tapTarget: CollapseTapTarget = CollapseTapTarget.Both,
    findMark: FindMark = FindMark.None,
) {
    val now = Clock.System.now().epochSeconds
    val surface = MaterialTheme.colorScheme.surface
    // Find in Comments' matches (the selected one strongest), the linked comment in the context view, then
    // comments new since your last visit, get a tinted background.
    val background = when {
        findMark == FindMark.Current -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f).compositeOver(surface)
        findMark == FindMark.Match -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f).compositeOver(surface)
        row.isFocused -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f).compositeOver(surface)
        row.isNew -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f).compositeOver(surface)
        else -> surface
    }
    SwipeActions(
        list = SwipeList.Comments,
        modifier = modifier,
        actionFor = { command ->
            when (command) {
                SwipeCommand.Upvote -> swipeActionOf(command, onTrigger = { onEvent(PostEvent.VoteComment(comment, comment.vote.toggled(VoteDirection.Up))) }).takeIf { capabilities.canVote }
                SwipeCommand.Downvote -> swipeActionOf(command, onTrigger = { onEvent(PostEvent.VoteComment(comment, comment.vote.toggled(VoteDirection.Down))) }).takeIf { capabilities.canDownvote }
                SwipeCommand.Collapse -> swipeActionOf(command, onTrigger = { onEvent(PostEvent.CollapseToTop(row.topLevelId)) })
                SwipeCommand.Reply -> swipeActionOf(command, onTrigger = { onEvent(PostEvent.Reply(comment)) }).takeIf { capabilities.canComment }
                SwipeCommand.Save -> swipeActionOf(command, on = comment.isSaved, onTrigger = { onEvent(PostEvent.ToggleSaveComment(comment)) }).takeIf { capabilities.canSave }
                else -> null
            }
        },
    ) {
        // "Tap to Collapse…": the whole comment, its author row or its text. A collapsed comment shows no text, so
        // any tap on it expands it again (unless taps are off). Long-press opens the ••• sheet everywhere.
        val collapse = { onEvent(PostEvent.ToggleCollapse(comment.id)) }
        val whole = tapTarget == CollapseTapTarget.Both || (row.isCollapsed && tapTarget != CollapseTapTarget.Off)
        val partTaps = Modifier.throttledCombinedClickable(onLongClick = onLongPress, onClick = collapse)
        Column(
            Modifier
                .fillMaxWidth()
                .background(background)
                .then(if (whole) partTaps else Modifier.longPressOnly(stringResource(DsRes.string.action_more), onLongPress)),
        ) {
            Row(Modifier.height(IntrinsicSize.Min).padding(start = Dimens.space8)) {
                ThreadRails(comment.depth)
                Column(
                    Modifier.weight(1f).padding(horizontal = Dimens.space8, vertical = Dimens.space8).animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(Dimens.space4),
                ) {
                    Row(
                        modifier = if (!whole && tapTarget == CollapseTapTarget.Header) partTaps else Modifier,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.space4),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val sources = LocalSharedElementSources.current
                        val stats = comment.stats()
                        OrbitMetaLine(Modifier.weight(1f)) {
                            item(flexible = true) {
                                // Inline reach (AUDIT T2): a tap beside the name collapses the comment instead.
                                OrbitTextLink(
                                    text = comment.author,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (comment.isSubmitter) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    textModifier = Modifier.orbitSharedBounds(UserNameKey(comment.author), source = "comment:${comment.id}"),
                                    onClick = {
                                        sources.claim(UserNameKey(comment.author), "comment:${comment.id}")
                                        onEvent(PostEvent.OpenUser(comment.author))
                                    },
                                )
                            }
                            item(content = { OrbitMetaText(compactCount(comment.score), color = comment.vote.tint(MaterialTheme.colorScheme.onSurfaceVariant)) })
                            item(content = { OrbitMetaText(relativeAge(comment.createdUtcSeconds, now), color = comment.vote.tint(MaterialTheme.colorScheme.onSurfaceVariant)) })
                            if (!stats.isPlain) item(dot = false, content = { ContentStatsRow(stats, now) })
                            comment.flair?.let { item(dot = false, content = { OrbitTagChip(it) }) }
                            if (comment.isSaved) {
                                item(dot = false, content = { Icon(Icons.Filled.Star, stringResource(DsRes.string.saved), Modifier.size(14.dp), tint = OrbitColors.Save) })
                            }
                        }
                        // The hidden-replies count grows in with the collapse that caused it.
                        OrbitPopVisibility(visible = row.isCollapsed && row.hiddenCount > 0, origin = TransformOrigin(1f, 0.5f), fast = true) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                content = { Text("+${row.hiddenCount}", Modifier.padding(horizontal = Dimens.space8), style = MaterialTheme.typography.labelMedium) },
                            )
                        }
                        // The comment's ••• (same sheet as a long-press). Inline reach like the author link: a
                        // tap just beside it collapses the comment instead.
                        Icon(
                            Icons.Filled.MoreVert,
                            stringResource(DsRes.string.action_more),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .throttledClickable(role = Role.Button, onClick = onLongPress)
                                .padding(Dimens.space2)
                                .size(Dimens.space16 + Dimens.space2),
                        )
                    }
                    if (!row.isCollapsed) {
                        MarkdownText(
                            comment.body,
                            modifier = if (!whole && tapTarget == CollapseTapTarget.Body) partTaps else Modifier,
                            linkedMedia = linkedMediaSlot(comment.id, mediaStyle, onEvent),
                            onLinkClick = { onEvent(PostEvent.OpenLink(it)) },
                        )
                    }
                }
            }
            OrbitDivider(style = OrbitDividerStyle.Faint)
        }
    }
}

/** How a comment stands in Find in Comments. */
enum class FindMark { None, Match, Current }

/** Long-press (with its haptic and accessibility action) where a tap should do nothing. */
@Composable
private fun Modifier.longPressOnly(label: String, onLongPress: () -> Unit): Modifier {
    val haptics = LocalHapticFeedback.current
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    return pointerInput(Unit) {
        detectTapGestures(
            onLongPress = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                currentOnLongPress()
            },
        )
    }.semantics {
        onLongClick(label) {
            onLongPress()
            true
        }
    }
}

/**
 * Find in Comments, docked above the keyboard: the search field, an "n/m" count and previous/next buttons that
 * wrap around. Enter goes to the next match.
 */
@Composable
fun FindInCommentsBar(find: CommentFind, onEvent: (PostEvent) -> Unit, modifier: Modifier = Modifier) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val hasMatches = find.matchIds.isNotEmpty()
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 3.dp,
    ) {
        Row(
            Modifier.padding(horizontal = Dimens.space4, vertical = Dimens.space4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OrbitTextField(
                value = find.query,
                onValueChange = { onEvent(PostEvent.FindQuery(it)) },
                modifier = Modifier.weight(1f).focusRequester(focus),
                style = OrbitTextFieldStyle.Borderless,
                placeholder = stringResource(Res.string.find_in_comments_hint),
                leadingIcon = Icons.Filled.Search,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onEvent(PostEvent.FindNext) }),
                trailing = if (find.query.isBlank()) {
                    null
                } else {
                    {
                        Text(
                            if (hasMatches) stringResource(Res.string.find_count, find.current + 1, find.matchIds.size) else stringResource(Res.string.find_no_matches),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = Dimens.space8),
                        )
                    }
                },
            )
            OrbitIconButton(
                onClick = { onEvent(PostEvent.FindPrevious) },
                enabled = hasMatches,
                content = { Icon(Icons.Filled.KeyboardArrowUp, stringResource(Res.string.find_previous)) },
            )
            OrbitIconButton(
                onClick = { onEvent(PostEvent.FindNext) },
                enabled = hasMatches,
                content = { Icon(Icons.Filled.KeyboardArrowDown, stringResource(Res.string.find_next)) },
            )
            OrbitIconButton(
                onClick = { onEvent(PostEvent.CloseFind) },
                content = { Icon(Icons.Filled.Close, stringResource(Res.string.find_close)) },
            )
        }
    }
}

/**
 * "N new comments", tap to see them. In the Live sort they're already in the list above you, so [icon] points up; a
 * thread that opened from the cache holds them back until the tap.
 */
@Composable
fun NewCommentsPill(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    OrbitPopVisibility(visible = count > 0, modifier = modifier, origin = TransformOrigin(0.5f, 0f)) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 4.dp,
            modifier = Modifier.clip(CircleShape).throttledClickable(role = Role.Button, onClick = onClick),
        ) {
            Row(
                Modifier.heightIn(min = Dimens.touchTarget).padding(horizontal = Dimens.space16),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.space4),
            ) {
                if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(Dimens.iconSmall))
                Text(pluralStringResource(Res.plurals.live_new_comments, count, count), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun MoreItem(more: CommentNode.More, loading: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(start = Dimens.space8).throttledClickable(enabled = !loading, onClick = onClick)) {
        ThreadRails(more.depth)
        OrbitTextButton(
            onClick = onClick,
            modifier = Modifier.padding(Dimens.space8),
            loading = loading,
            content = { Text(if (more.count > 0) stringResource(Res.string.post_load_more, more.count) else stringResource(Res.string.post_continue_thread)) },
        )
    }
}

/** Context view: "Load parent comments…" above the linked comment's thread. */
@Composable
fun LoadParentsRow(loading: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().padding(horizontal = Dimens.space8, vertical = Dimens.space4),
        content = { OrbitTextButton(onClick = onClick, loading = loading, content = { Text(stringResource(Res.string.post_load_parents)) }) },
    )
    OrbitDivider(style = OrbitDividerStyle.Faint)
}

/** Context view footer: leave the isolated thread for the whole post. */
@Composable
fun ViewAllCommentsRow(commentCount: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().padding(Dimens.space16),
        contentAlignment = Alignment.Center,
    ) {
        OrbitFilledTonalButton(
            onClick = onClick,
            content = { Text(pluralStringResource(Res.plurals.post_view_all_comments, commentCount, compactCount(commentCount))) },
        )
    }
}

/**
 * Apollo's floating jump button: tap for the next thread (or next new comment), press and hold to go back
 * one. Shows how many new comments there are when it steps through them.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun JumpButton(newCount: Int, onJump: () -> Unit, onJumpBack: () -> Unit, modifier: Modifier = Modifier) {
    OrbitBadgedBox(
        badge = if (newCount > 0) compactCount(newCount) else null,
        modifier = modifier,
        // Tapping through threads quickly is the point of this button, so it sees every tap.
        content = { CompositionLocalProvider(LocalClickThrottleWindow provides Duration.ZERO, content = { JumpSurface(onJump, onJumpBack) }) },
    )
}

@Composable
private fun JumpSurface(onJump: () -> Unit, onJumpBack: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    // The press shrinks the button a little, confirming the tap before the list moves.
    val interactions = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier.pressScale(interactions),
        shape = FloatingActionButtonDefaults.smallShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 6.dp,
    ) {
        Box(
            Modifier
                .size(48.dp)
                .throttledCombinedClickable(
                    interactionSource = interactions,
                    indication = LocalIndication.current,
                    onClickLabel = stringResource(Res.string.post_next_comment),
                    onLongClickLabel = stringResource(Res.string.post_previous_comment),
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onJumpBack()
                    },
                    onClick = onJump,
                ),
            contentAlignment = Alignment.Center,
            content = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(Res.string.post_next_comment)) },
        )
    }
}

@Composable
private fun ThreadRails(depth: Int) {
    repeat(depth) { level ->
        Box(
            Modifier
                .padding(start = if (level == 0) 0.dp else Dimens.threadIndent - 2.dp)
                .width(2.dp)
                .fillMaxHeight()
                .background(OrbitColors.rail(level + 1)),
        )
    }
}

/**
 * The comment sort: a button with the current sort's icon and name (both cross-fade when it changes) that opens
 * the shared sort sheet.
 */
@Composable
fun CommentSortMenu(current: CommentSort, options: List<CommentSort>, onSelect: (CommentSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    OrbitTextButton(onClick = { open = true }) {
        OrbitCrossfade(targetState = current, fast = true) { sort ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(sort.icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(sort.label())
            }
        }
    }
    if (open) {
        ActionSheet(
            title = stringResource(Res.string.sort_comments_by),
            onDismiss = { open = false },
            actions = options.map { sort -> SheetAction(sort.label(), sort.icon, selected = sort == current) { onSelect(sort) } },
        )
    }
}

@Composable
private fun PostHeaderMenu(
    post: Post,
    isMine: Boolean,
    allCollapsed: Boolean,
    isSavingMedia: Boolean,
    capabilities: SourceCapabilities,
    onEvent: (PostEvent) -> Unit,
    onRequestDelete: () -> Unit,
    onFollowUp: (PostFollowUp) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    ActionSheetButton(contentDescription = stringResource(DsRes.string.action_more), title = post.title) {
        buildList {
            add(SheetAction(stringResource(DsRes.string.action_author, post.author), Icons.Filled.Person) { onEvent(PostEvent.OpenUser(post.author)) })
            if (post.selfText.isNotBlank()) {
                add(SheetAction(stringResource(DsRes.string.action_select_text), Icons.Filled.Create) { onFollowUp(PostFollowUp.SelectText(post.selfText)) })
            }
            add(SheetAction(stringResource(DsRes.string.action_share), Icons.Filled.Share) { onFollowUp(PostFollowUp.Share(post.shareContent(), post.title)) })
            add(SheetAction(stringResource(DsRes.string.action_share_as_image), Icons.Filled.Face) { onFollowUp(PostFollowUp.PostImage) })
            if (capabilities.canReport) add(SheetAction(stringResource(DsRes.string.action_report), Icons.Filled.Warning, destructive = true) { onFollowUp(PostFollowUp.Report(post.ref.key)) })
            // Edit, Mark NSFW / Spoiler and Delete on your own post.
            addAll(
                ownPostActions(post, isMine, capabilities) { action ->
                    when (action) {
                        OwnPostAction.Edit -> onEvent(PostEvent.EditPost)
                        OwnPostAction.RequestDelete -> onRequestDelete()
                        is OwnPostAction.SetNsfw -> onEvent(PostEvent.SetNsfw(action.nsfw))
                        is OwnPostAction.SetSpoiler -> onEvent(PostEvent.SetSpoiler(action.spoiler))
                        OwnPostAction.SetFlair -> onEvent(PostEvent.OpenFlairPicker)
                    }
                },
            )
            add(
                SheetAction(
                    if (allCollapsed) stringResource(Res.string.expand_child_comments) else stringResource(Res.string.collapse_child_comments),
                    if (allCollapsed) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                ) { onEvent(PostEvent.ToggleCollapseAll) },
            )
            if (capabilities.canCrosspost) add(SheetAction(stringResource(DsRes.string.action_crosspost), Icons.Filled.Refresh) { onEvent(PostEvent.Crosspost) })
            // Apollo's Save Image / Save GIF / Download Video and Share Album Link; hidden while a save runs.
            if (!isSavingMedia) addAll(postMediaActions(post.media, post.albumLink(), onSave = { onEvent(PostEvent.SaveMedia) }))
            add(SheetAction(stringResource(Res.string.find_in_comments), Icons.Filled.Search) { onEvent(PostEvent.OpenFind) })
            add(SheetAction(stringResource(DsRes.string.action_go_to_subreddit, post.subreddit), Icons.AutoMirrored.Filled.ArrowForward) { onEvent(PostEvent.OpenSubreddit(post.subreddit)) })
            add(SheetAction(stringResource(DsRes.string.action_open_in_browser), Icons.AutoMirrored.Filled.ExitToApp) { uriHandler.openUri(post.webUrl) })
        }
    }
}

/**
 * The comment ••• sheet (button or long-press), in Apollo's order; Edit/Delete only on your own comments,
 * View All Replies on comments with replies (outside their own thread), Parent Comment ([onParent]) below the
 * top level, and only what the source can do.
 */
@Composable
fun commentActions(
    comment: CommentNode.Comment,
    topLevelId: String,
    isMine: Boolean,
    onEvent: (PostEvent) -> Unit,
    onRequestDelete: () -> Unit,
    capabilities: SourceCapabilities = SourceCapabilities.All,
    onFollowUp: (PostFollowUp) -> Unit = {},
    onParent: (() -> Unit)? = null,
    canViewReplies: Boolean = false,
): List<SheetAction> = buildList {
    if (capabilities.canVote) add(
        SheetAction(if (comment.vote == VoteDirection.Up) stringResource(DsRes.string.action_undo_upvote) else stringResource(DsRes.string.action_upvote), Icons.Filled.KeyboardArrowUp) {
            onEvent(PostEvent.VoteComment(comment, comment.vote.toggled(VoteDirection.Up)))
        },
    )
    if (capabilities.canDownvote) add(
        SheetAction(if (comment.vote == VoteDirection.Down) stringResource(DsRes.string.action_undo_downvote) else stringResource(DsRes.string.action_downvote), Icons.Filled.KeyboardArrowDown) {
            onEvent(PostEvent.VoteComment(comment, comment.vote.toggled(VoteDirection.Down)))
        },
    )
    if (capabilities.canSave) add(SheetAction(if (comment.isSaved) stringResource(DsRes.string.action_unsave) else stringResource(DsRes.string.action_save), Icons.Filled.Star) { onEvent(PostEvent.ToggleSaveComment(comment)) })
    if (capabilities.canComment) add(SheetAction(stringResource(DsRes.string.action_reply), Icons.Filled.Edit) { onEvent(PostEvent.Reply(comment)) })
    add(SheetAction(stringResource(DsRes.string.action_author, comment.author), Icons.Filled.Person) { onEvent(PostEvent.OpenUser(comment.author)) })
    add(SheetAction(stringResource(DsRes.string.action_select_text), Icons.Filled.Create) { onFollowUp(PostFollowUp.SelectText(comment.body)) })
    add(SheetAction(stringResource(DsRes.string.action_share), Icons.Filled.Share) { onFollowUp(PostFollowUp.Share(comment.shareContent(), null)) })
    add(SheetAction(stringResource(DsRes.string.action_share_as_image), Icons.Filled.Face) { onFollowUp(PostFollowUp.CommentImage(comment)) })
    add(SheetAction(stringResource(Res.string.collapse_to_top), Icons.Filled.KeyboardArrowUp) { onEvent(PostEvent.CollapseToTop(topLevelId)) })
    if (capabilities.canReport) add(SheetAction(stringResource(DsRes.string.action_report), Icons.Filled.Warning, destructive = true) { onFollowUp(PostFollowUp.Report(comment.ref.key)) })
    if (canViewReplies) add(SheetAction(stringResource(Res.string.view_all_replies), Icons.Filled.KeyboardArrowDown) { onEvent(PostEvent.ViewReplies(comment)) })
    if (onParent != null) add(SheetAction(stringResource(Res.string.parent_comment), Icons.AutoMirrored.Filled.ArrowBack, onClick = onParent))
    if (isMine && capabilities.canEditOwn) {
        add(SheetAction(stringResource(DsRes.string.action_edit), Icons.Filled.Create) { onEvent(PostEvent.EditComment(comment)) })
        add(SheetAction(stringResource(DsRes.string.action_delete), Icons.Filled.Delete, destructive = true, onClick = onRequestDelete))
    }
}

/** A sheet or dialog that the post's or a comment's ••• leads to. */
sealed interface PostFollowUp {
    data class Share(val content: ShareContent, val title: String?) : PostFollowUp
    data object PostImage : PostFollowUp
    data class CommentImage(val comment: CommentNode.Comment) : PostFollowUp

    /** [key] is the reported item's `ContentRef.key`. */
    data class Report(val key: String) : PostFollowUp
    data class SelectText(val text: String) : PostFollowUp
}
