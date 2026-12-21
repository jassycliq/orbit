package com.jassycliq.orbit.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/** Semantic colors that don't come from the Material scheme: vote states and comment thread rails. */
object OrbitColors {
    val Upvote = Color(0xFFFF8B60)
    val Downvote = Color(0xFF9494FF)
    val Save = Color(0xFF4CAF50)
    val Reply = Color(0xFF42A5F5)
    val Collapse = Color(0xFF8D6E63)

    /** Colored indentation rails, one per depth (wraps), like Apollo's threaded comments. */
    val ThreadRails = listOf(
        Color(0xFFE57373),
        Color(0xFFFFB74D),
        Color(0xFFFFF176),
        Color(0xFF81C784),
        Color(0xFF4FC3F7),
        Color(0xFF7986CB),
        Color(0xFFBA68C8),
    )

    fun rail(depth: Int): Color = ThreadRails[(depth - 1).coerceAtLeast(0) % ThreadRails.size]
}
