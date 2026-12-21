package com.example.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/**
 * Marks a title as a heading so TalkBack users can jump between sections
 * (WCAG 1.3.1 / 2.4.6).
 */
fun Modifier.a11yHeading(): Modifier = this.semantics { heading() }

/** "3:07" / "1:02:15" style text for spoken and visual time labels. */
fun formatSpokenDuration(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return buildString {
        if (hours > 0) append("$hours hour${if (hours == 1L) "" else "s"} ")
        if (minutes > 0 || hours > 0) append("$minutes minute${if (minutes == 1L) "" else "s"} ")
        append("$seconds second${if (seconds == 1L) "" else "s"}")
    }
}
