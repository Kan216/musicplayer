package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.size

/**
 * Sonora's motion vocabulary: a few short, spring-based responses so every tap visibly "lands".
 * Durations stay under ~250ms and all of it follows the system animation scale, so
 * "Remove animations" in Android settings turns it off.
 */
object SonoraMotion {
    /** Press-down / release: quick and slightly bouncy. */
    fun <T> press() = spring<T>(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)

    /** Screens and sheets settling into place. */
    fun <T> settle() = spring<T>(dampingRatio = 0.9f, stiffness = 420f)

    /** Content swaps (tab changes, icon swaps). */
    fun <T> quick(durationMs: Int = 180, delayMs: Int = 0) =
        tween<T>(durationMillis = durationMs, delayMillis = delayMs, easing = FastOutSlowInEasing)
}

/** Shrinks slightly while pressed and springs back on release. */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
    shape: Shape? = null,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = SonoraMotion.press(),
        label = "press_scale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
        // Clipping here (instead of a separate .clip) keeps the ripple inside the scaled shape.
        if (shape != null) {
            this.shape = shape
            clip = true
        }
    }
}

/** `clickable` with a ripple plus the press-scale response. Put it early in a modifier chain. */
fun Modifier.pressClickable(
    onClick: () -> Unit,
    onClickLabel: String? = null,
    role: Role? = null,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    shape: Shape? = null,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    this
        .pressScale(interaction, pressedScale, shape)
        .clickable(
            interactionSource = interaction,
            indication = ripple(),
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onClick = onClick,
        )
}

/** Play/pause glyph that crossfades with a small scale pop instead of snapping. */
@Composable
fun AnimatedPlayPauseIcon(
    isPlaying: Boolean,
    contentDescription: String?,
    tint: Color,
    size: Dp,
) {
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            (scaleIn(SonoraMotion.press(), initialScale = 0.6f) + fadeIn(SonoraMotion.quick(120))) togetherWith
                (scaleOut(SonoraMotion.quick(120), targetScale = 0.6f) + fadeOut(SonoraMotion.quick(90)))
        },
        label = "play_pause_icon",
    ) { playing ->
        Icon(
            imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size),
        )
    }
}

/** Heart that gives a short bounce when it changes (not on first display). */
@Composable
fun AnimatedLikeIcon(
    isLiked: Boolean,
    contentDescription: String?,
    likedTint: Color,
    tint: Color,
    size: Dp,
) {
    val scale = remember { Animatable(1f) }
    var first by remember { androidx.compose.runtime.mutableStateOf(true) }
    LaunchedEffect(isLiked) {
        if (first) {
            first = false
            return@LaunchedEffect
        }
        scale.snapTo(if (isLiked) 0.7f else 0.85f)
        scale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f))
    }
    Icon(
        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
        contentDescription = contentDescription,
        tint = if (isLiked) likedTint else tint,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
    )
}
