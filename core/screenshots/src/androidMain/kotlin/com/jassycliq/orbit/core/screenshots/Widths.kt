package com.jassycliq.orbit.core.screenshots

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The widths a list row has to look right at: a phone, a two-pane list pane, a small phone, and tighter than any of
 * them (split screen).
 */
val RowWidths: List<Dp> = listOf(411.dp, 360.dp, 320.dp, 280.dp)

/** A window that fits every one of [RowWidths] beside each other. */
const val ROW_WIDTHS_WINDOW = "w1420dp-h1000dp-xlarge-long-notround-any-hdpi-keyshidden-nonav"

/**
 * Like [snapshot], with the same [rows] in a column per width in [RowWidths]: a row lays out from the width it gets, not
 * from the window. Run it with `@Config(qualifiers = ROW_WIDTHS_WINDOW)`.
 */
fun widthsSnapshot(name: String, dark: Boolean = false, fontScale: Float = 1f, rows: @Composable () -> Unit) = snapshot(name, dark = dark, fontScale = fontScale) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        RowWidths.forEach { width -> Column(Modifier.width(width), content = { rows() }) }
    }
}
