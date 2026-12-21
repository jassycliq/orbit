package com.jassycliq.orbit.feature.composer

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.jassycliq.orbit.core.screenshots.ScreenshotTest
import com.jassycliq.orbit.core.screenshots.snapshot
import com.jassycliq.orbit.feature.composer.screen.ComposerScreen
import org.junit.Test

class ComposerScreenshots : ScreenshotTest() {
    @Test
    fun reply() = snapshot("composer_reply") {
        val body = "Totally agree, the **button groups** are my favorite part."
        ComposerUi(
            ComposerState(
                mode = ComposerScreen.Reply(
                    parentKey = "comment:c1",
                    parentAuthor = "pixel_pusher",
                    context = "Button groups and the new FAB menu first.",
                ),
                title = "Reply",
                submitLabel = "Send",
                body = TextFieldValue(body, TextRange(body.length)),
                hasBody = true,
                post = null,
                showPreview = false,
                isSubmitting = false,
                canSubmit = true,
                error = null,
                confirmDiscard = false,
                guardsBack = true,
                mentions = null,
                isUploadingPhoto = false,
                uploadError = null,
                eventSink = {},
            ),
        )
    }
}
