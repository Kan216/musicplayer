package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Design tokens (Phase 3 of docs/UX_IMPROVEMENT_PLAN.md). Use these instead of raw dp radii
 * and spacing so screens stay consistent; CI greps for raw `RoundedCornerShape(<n>.dp)`.
 */
object SonoraSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    /** Horizontal screen gutter. */
    val gutter = 20.dp
    val xl = 24.dp
}

object SonoraShape {
    /** Small badges and progress tracks. */
    val xs = RoundedCornerShape(6.dp)
    /** Thumbnails and small tiles. */
    val sm = RoundedCornerShape(10.dp)
    /** List rows, cards and inputs. */
    val md = RoundedCornerShape(14.dp)
    /** Large cards and sheets' inner panels. */
    val lg = RoundedCornerShape(20.dp)
    /** Hero artwork and full panels. */
    val xl = RoundedCornerShape(28.dp)
    /** Chips and pills. */
    val pill = RoundedCornerShape(50)
}
