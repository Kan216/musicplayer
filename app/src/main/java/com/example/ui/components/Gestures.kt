package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Swipe left/right to skip, with the content following the finger (U5) and a haptic tick when
 * the swipe commits. Optionally, swiping up past [threshold] calls [onSwipeUp] (U6, mini player).
 * Every gesture has a visible button alternative, so this is purely an accelerator.
 */
fun Modifier.swipeToSkip(
    key: Any?,
    onNext: () -> Unit,
    onPrevious: (() -> Unit)? = null,
    onSwipeUp: (() -> Unit)? = null,
    threshold: Dp = 72.dp,
    maxRotationDegrees: Float = 0f,
): Modifier = composed {
    val offsetX = remember(key) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val thresholdPx = with(LocalDensity.current) { threshold.toPx() }

    this
        .graphicsLayer {
            translationX = offsetX.value
            val fraction = (abs(offsetX.value) / (thresholdPx * 3f)).coerceIn(0f, 1f)
            alpha = 1f - fraction * 0.5f
            rotationZ = maxRotationDegrees * (offsetX.value / (thresholdPx * 3f)).coerceIn(-1f, 1f)
        }
        .pointerInput(key) {
            var dx = 0f
            var dy = 0f
            detectDragGestures(
                onDragStart = { dx = 0f; dy = 0f },
                onDragCancel = { scope.launch { offsetX.animateTo(0f, spring()) } },
                onDragEnd = {
                    val horizontal = abs(dx) >= abs(dy)
                    when {
                        horizontal && dx <= -thresholdPx -> {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            scope.launch {
                                offsetX.animateTo(-size.width.toFloat(), tween(140))
                                onNext()
                                offsetX.snapTo(0f)
                            }
                        }
                        horizontal && dx >= thresholdPx && onPrevious != null -> {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            scope.launch {
                                offsetX.animateTo(size.width.toFloat(), tween(140))
                                onPrevious()
                                offsetX.snapTo(0f)
                            }
                        }
                        !horizontal && dy <= -thresholdPx && onSwipeUp != null -> {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch { offsetX.animateTo(0f, spring()) }
                            onSwipeUp()
                        }
                        else -> scope.launch { offsetX.animateTo(0f, spring()) }
                    }
                },
                onDrag = { change, amount ->
                    change.consume()
                    dx += amount.x
                    dy += amount.y
                    if (abs(dx) >= abs(dy)) {
                        // Resist dragging toward a direction that has no action.
                        val target = if (dx > 0 && onPrevious == null) dx / 4f else dx
                        scope.launch { offsetX.snapTo(target) }
                    }
                },
            )
        }
}
