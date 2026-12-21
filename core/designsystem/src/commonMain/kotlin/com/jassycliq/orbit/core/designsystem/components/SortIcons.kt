package com.jassycliq.orbit.core.designsystem.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import com.jassycliq.orbit.core.model.CommentSort
import com.jassycliq.orbit.core.model.FeedSort
import com.jassycliq.orbit.core.model.ProfileSort
import com.jassycliq.orbit.core.model.SearchSort

// One icon per sort, next to the labels in ModelLabels.kt: the Sort button shows the current sort's icon and
// the sort sheet shows each option's, so a sort looks the same in every list that offers it.

val FeedSort.icon: ImageVector
    get() = when (this) {
        FeedSort.Best -> Icons.Filled.Star
        FeedSort.Hot -> SortIcons.Hot
        FeedSort.New -> SortIcons.New
        FeedSort.Top -> SortIcons.Top
        FeedSort.Rising -> SortIcons.Rising
        FeedSort.Controversial -> SortIcons.Controversial
    }

val SearchSort.icon: ImageVector
    get() = when (this) {
        SearchSort.Relevance -> SortIcons.Relevance
        SearchSort.Hot -> SortIcons.Hot
        SearchSort.Top -> SortIcons.Top
        SearchSort.New -> SortIcons.New
        SearchSort.Comments -> SortIcons.Comments
    }

val ProfileSort.icon: ImageVector
    get() = when (this) {
        ProfileSort.New -> SortIcons.New
        ProfileSort.Hot -> SortIcons.Hot
        ProfileSort.Top -> SortIcons.Top
        ProfileSort.Controversial -> SortIcons.Controversial
    }

val CommentSort.icon: ImageVector
    get() = when (this) {
        CommentSort.Confidence -> Icons.Filled.Star
        CommentSort.Top -> SortIcons.Top
        CommentSort.New -> SortIcons.New
        CommentSort.Controversial -> SortIcons.Controversial
        CommentSort.Old -> SortIcons.Old
        CommentSort.QA -> SortIcons.QuestionAnswer
        CommentSort.Live -> SortIcons.Live
    }

/** The sort glyphs material-icons-core lacks (paths from Material Icons, Apache 2.0). */
object SortIcons {
    val Hot: ImageVector by lazy {
        icon(
            "Whatshot", // not-ui-text: vector name
            "M13.5.67s.74 2.65.74 4.8c0 2.06-1.35 3.73-3.41 3.73-2.07 0-3.63-1.67-3.63-3.73l.03-.36C5.21 7.51 4 10.62 4 14" +
                "c0 4.42 3.58 8 8 8s8-3.58 8-8C20 8.61 17.41 3.8 13.5.67zM11.71 19c-1.78 0-3.22-1.4-3.22-3.14 0-1.62 1.05-2.76 " +
                "2.81-3.12 1.77-.36 3.6-1.21 4.62-2.58.39 1.29.59 2.65.59 4.04 0 2.65-2.15 4.8-4.8 4.8z",
        )
    }
    val New: ImageVector by lazy {
        icon(
            "NewReleases", // not-ui-text: vector name
            "M23 12l-2.44-2.78.34-3.68-3.61-.82-1.89-3.18L12 3 8.6 1.54 6.71 4.72l-3.61.81.34 3.68L1 12l2.44 2.78-.34 3.69 " +
                "3.61.82 1.89 3.18L12 21l3.4 1.46 1.89-3.18 3.61-.82-.34-3.68L23 12zm-10 5h-2v-2h2v2zm0-4h-2V7h2v6z",
        )
    }
    val Top: ImageVector by lazy {
        icon(
            "EmojiEvents", // not-ui-text: vector name
            "M19 5h-2V3H7v2H5c-1.1 0-2 .9-2 2v1c0 2.55 1.92 4.63 4.39 4.94.63 1.5 1.98 2.63 3.61 2.96V19H7v2h10v-2h-4v-3.1" +
                "c1.63-.33 2.98-1.46 3.61-2.96C19.08 12.63 21 10.55 21 8V7c0-1.1-.9-2-2-2zM5 8V7h2v3.82C5.84 10.4 5 9.3 5 8z" +
                "m14 0c0 1.3-.84 2.4-2 2.82V7h2v1z",
        )
    }
    val Rising: ImageVector by lazy {
        icon("TrendingUp", "M16 6l2.29 2.29-4.88 4.88-4-4L2 16.59 3.41 18l6-6 4 4 6.3-6.29L22 12V6z") // not-ui-text: vector name
    }
    val Controversial: ImageVector by lazy {
        icon(
            "Bolt", // not-ui-text: vector name
            "M11 21h-1l1-7H7.5c-.58 0-.57-.32-.38-.66.19-.34.05-.08.07-.12C8.48 10.94 10.42 7.54 13 3h1l-1 7h3.5c.49 0 .56.33" +
                ".47.51l-.07.15C12.96 17.55 11 21 11 21z",
        )
    }
    val Relevance: ImageVector by lazy {
        icon(
            "GpsFixed", // not-ui-text: vector name
            "M12 8c-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4-1.79-4-4-4zm8.94 3c-.46-4.17-3.77-7.48-7.94-7.94V1h-2v2.06" +
                "C6.83 3.52 3.52 6.83 3.06 11H1v2h2.06c.46 4.17 3.77 7.48 7.94 7.94V23h2v-2.06c4.17-.46 7.48-3.77 7.94-7.94H23v-2" +
                "h-2.06zM12 19c-3.87 0-7-3.13-7-7s3.13-7 7-7 7 3.13 7 7-3.13 7-7 7z",
        )
    }
    val Comments: ImageVector by lazy {
        icon("ChatBubble", "M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2z") // not-ui-text: vector name
    }
    val Old: ImageVector by lazy {
        icon(
            "History", // not-ui-text: vector name
            "M13 3c-4.97 0-9 4.03-9 9H1l3.89 3.89.07.14L9 12H6c0-3.87 3.13-7 7-7s7 3.13 7 7-3.13 7-7 7c-1.93 0-3.68-.79-4.94-2.06" +
                "l-1.42 1.42C8.27 19.99 10.51 21 13 21c4.97 0 9-4.03 9-9s-4.03-9-9-9zm-1 5v5l4.28 2.54.72-1.21-3.5-2.08V8H12z",
        )
    }
    val QuestionAnswer: ImageVector by lazy {
        icon(
            "QuestionAnswer", // not-ui-text: vector name
            "M21 6h-2v9H6v2c0 .55.45 1 1 1h11l4 4V7c0-.55-.45-1-1-1zm-4 6V3c0-.55-.45-1-1-1H3c-.55 0-1 .45-1 1v14l4-4h10" +
                "c.55 0 1-.45 1-1z",
        )
    }
    val Live: ImageVector by lazy {
        icon(
            "Sensors", // not-ui-text: vector name
            "M7.76 16.24C6.67 15.16 6 13.66 6 12s.67-3.16 1.76-4.24l1.42 1.42C8.45 9.9 8 10.9 8 12c0 1.1.45 2.1 1.17 2.83" +
                "l-1.41 1.41zm8.48 0C17.33 15.16 18 13.66 18 12s-.67-3.16-1.76-4.24l-1.42 1.42C15.55 9.9 16 10.9 16 12" +
                "c0 1.1-.45 2.1-1.17 2.83l1.41 1.41zM12 10c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm8 2c0 2.21-.9 4.21-2.35 " +
                "5.65l1.42 1.42C20.88 17.26 22 14.76 22 12s-1.12-5.26-2.93-7.07l-1.42 1.42C19.1 7.79 20 9.79 20 12zM6.35 6.35" +
                "L4.93 4.93C3.12 6.74 2 9.24 2 12s1.12 5.26 2.93 7.07l1.42-1.42C4.9 16.21 4 14.21 4 12s.9-4.21 2.35-5.65z",
        )
    }

    private fun icon(name: String, pathData: String): ImageVector =
        // not-ui-text: vector name
        ImageVector.Builder(name = "Orbit.$name", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(pathData = addPathNodes(pathData), fill = SolidColor(Color.Black))
            .build()
}
