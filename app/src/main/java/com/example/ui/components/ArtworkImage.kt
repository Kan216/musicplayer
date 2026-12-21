package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import com.example.R

@DrawableRes
fun resolveLocalArtworkRes(artworkKey: String): Int {
    return when (artworkKey) {
        "img_album_midnight" -> R.drawable.img_album_midnight
        "img_album_velvet" -> R.drawable.img_album_velvet
        "img_album_horizon" -> R.drawable.img_album_horizon
        "img_album_pulse" -> R.drawable.img_album_pulse
        else -> R.drawable.img_album_midnight
    }
}

fun resolveArtworkAccent(artworkKey: String): Color {
    return when (artworkKey) {
        "img_album_midnight" -> Color(0xFF1F6E61)
        "img_album_velvet" -> Color(0xFF8A6128)
        "img_album_horizon" -> Color(0xFF284B6E)
        "img_album_pulse" -> Color(0xFF7B3349)
        else -> Color(0xFF1F6E61)
    }
}

@Composable
fun ArtworkImage(
    artworkKey: String,
    contentDescription: String? = stringResource(R.string.cd_album_art),
    modifier: Modifier = Modifier,
) {
    if (artworkKey.startsWith("http://") || artworkKey.startsWith("https://") || artworkKey.startsWith("file:")) {
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.surfaceContainerLow,
                    )
                )
            )
        ) {
            AsyncImage(
                model = artworkKey,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                // Fall back to bundled art if a cover is missing or offline.
                error = painterResource(R.drawable.img_album_midnight),
                modifier = Modifier.fillMaxSize(),
            )
        }
    } else {
        Image(
            painter = painterResource(id = resolveLocalArtworkRes(artworkKey)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}
