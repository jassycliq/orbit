package com.jassycliq.orbit.feature.composer

import androidx.compose.runtime.Composable
import com.jassycliq.orbit.core.model.MarkdownAction
import com.jassycliq.orbit.core.model.PostSubmission
import com.jassycliq.orbit.core.model.SubmissionProblem
import com.jassycliq.orbit.feature.composer.resources.Res
import com.jassycliq.orbit.feature.composer.resources.markdown_bold
import com.jassycliq.orbit.feature.composer.resources.markdown_bulleted_list
import com.jassycliq.orbit.feature.composer.resources.markdown_code
import com.jassycliq.orbit.feature.composer.resources.markdown_code_block
import com.jassycliq.orbit.feature.composer.resources.markdown_heading
import com.jassycliq.orbit.feature.composer.resources.markdown_italic
import com.jassycliq.orbit.feature.composer.resources.markdown_link
import com.jassycliq.orbit.feature.composer.resources.markdown_numbered_list
import com.jassycliq.orbit.feature.composer.resources.markdown_quote
import com.jassycliq.orbit.feature.composer.resources.markdown_spoiler
import com.jassycliq.orbit.feature.composer.resources.markdown_strikethrough
import com.jassycliq.orbit.feature.composer.resources.markdown_subreddit_mention
import com.jassycliq.orbit.feature.composer.resources.markdown_superscript
import com.jassycliq.orbit.feature.composer.resources.markdown_user_mention
import com.jassycliq.orbit.feature.composer.resources.problem_bad_link
import com.jassycliq.orbit.feature.composer.resources.problem_flair_required
import com.jassycliq.orbit.feature.composer.resources.problem_no_crosspost
import com.jassycliq.orbit.feature.composer.resources.problem_no_image
import com.jassycliq.orbit.feature.composer.resources.problem_no_subreddit
import com.jassycliq.orbit.feature.composer.resources.problem_no_title
import com.jassycliq.orbit.feature.composer.resources.problem_title_too_long
import org.jetbrains.compose.resources.stringResource

/** The composer's wording for why [submission] can't be posted yet. */
@Composable
fun SubmissionProblem.message(submission: PostSubmission): String = when (this) {
    SubmissionProblem.NoSubreddit -> stringResource(Res.string.problem_no_subreddit)
    SubmissionProblem.NoTitle -> stringResource(Res.string.problem_no_title)
    SubmissionProblem.TitleTooLong -> stringResource(Res.string.problem_title_too_long, PostSubmission.MAX_TITLE)
    SubmissionProblem.BadLink -> stringResource(Res.string.problem_bad_link)
    SubmissionProblem.NoImage -> stringResource(Res.string.problem_no_image)
    SubmissionProblem.NoCrosspost -> stringResource(Res.string.problem_no_crosspost)
    SubmissionProblem.FlairRequired ->
        stringResource(Res.string.problem_flair_required, PostSubmission.normalizeSubreddit(submission.subreddit))
}

/** Accessibility label for a markdown bar button. */
@Composable
fun MarkdownAction.label(): String = stringResource(
    when (this) {
        MarkdownAction.Bold -> Res.string.markdown_bold
        MarkdownAction.Italic -> Res.string.markdown_italic
        MarkdownAction.Link -> Res.string.markdown_link
        MarkdownAction.SubredditMention -> Res.string.markdown_subreddit_mention
        MarkdownAction.UserMention -> Res.string.markdown_user_mention
        MarkdownAction.Strikethrough -> Res.string.markdown_strikethrough
        MarkdownAction.Spoiler -> Res.string.markdown_spoiler
        MarkdownAction.Superscript -> Res.string.markdown_superscript
        MarkdownAction.InlineCode -> Res.string.markdown_code
        MarkdownAction.Heading -> Res.string.markdown_heading
        MarkdownAction.Quote -> Res.string.markdown_quote
        MarkdownAction.BulletList -> Res.string.markdown_bulleted_list
        MarkdownAction.NumberedList -> Res.string.markdown_numbered_list
        MarkdownAction.CodeBlock -> Res.string.markdown_code_block
    },
)
