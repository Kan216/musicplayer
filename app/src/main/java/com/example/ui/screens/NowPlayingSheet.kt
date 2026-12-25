package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.ui.components.SonoraMotion
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.draw.blur
import android.os.Build
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.SonoraShape
import com.example.data.local.SongEntity
import com.example.playback.PlaybackUiState
import com.example.playback.RepeatModeState
import com.example.ui.components.a11yHeading
import com.example.ui.components.formatSpokenDuration
import com.example.data.lyrics.LrcParser
import com.example.ui.components.ArtworkImage
import com.example.ui.components.AnimatedLikeIcon
import com.example.ui.components.AnimatedPlayPauseIcon
import com.example.ui.components.pressScale
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.ui.components.swipeToSkip
import com.example.ui.components.SourceQualityBadge
import com.example.ui.components.formatDuration
import com.example.ui.components.resolveArtworkAccent

private enum class PlayerOverlayMode { ARTWORK, LYRICS, QUEUE }

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    isLiked: Boolean,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onLikeToggle: () -> Unit,
    onAddToPlaylistClick: (SongEntity) -> Unit,
    onJumpToQueueSong: (SongEntity) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val song = playbackState.currentSong ?: return

    var mode by remember { mutableStateOf(PlayerOverlayMode.ARTWORK) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableFloatStateOf(0f) }

    val accentColor by animateColorAsState(
        targetValue = resolveArtworkAccent(song.artworkKey),
        label = "now_playing_accent",
    )

    val displayPositionMs = if (isDraggingSlider) dragPositionMs.toLong() else playbackState.positionMs
    val safeDurationMs = playbackState.durationMs.coerceAtLeast(1L)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        NowPlayingBackdrop(artworkKey = song.artworkKey, accent = accentColor)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("now_playing_close"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(SonoraShape.sm)
                        .clickable {
                            onDismiss()
                            onOpenAlbum(song.albumId)
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = song.albumTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = { onAddToPlaylistClick(song) },
                    modifier = Modifier.testTag("now_playing_add_playlist"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                        contentDescription = stringResource(R.string.cd_add_to_playlist),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Main Content Area (Artwork / Lyrics / Queue)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = mode,
                    transitionSpec = {
                        (fadeIn(SonoraMotion.quick(200)) + scaleIn(SonoraMotion.settle(), initialScale = 0.96f)) togetherWith
                            fadeOut(SonoraMotion.quick(120))
                    },
                    contentAlignment = Alignment.Center,
                    label = "player_mode",
                ) { shownMode ->
                    when (shownMode) {
                        PlayerOverlayMode.ARTWORK -> {
                            // Artwork settles back when paused and springs forward on play.
                            val artScale by animateFloatAsState(
                                targetValue = if (playbackState.isPlaying) 1f else 0.82f,
                                animationSpec = spring(dampingRatio = 0.62f, stiffness = 260f),
                                label = "artwork_scale",
                            )
                            ArtworkImage(
                                artworkKey = song.artworkKey,
                                contentDescription = "Artwork for ${song.albumTitle}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .swipeToSkip(
                                        key = song.id,
                                        onNext = onNext,
                                        onPrevious = onPrevious,
                                        maxRotationDegrees = 6f,
                                    )
                                    .graphicsLayer {
                                        scaleX = artScale
                                        scaleY = artScale
                                    }
                                    .shadow(
                                        elevation = 40.dp,
                                        shape = SonoraShape.lg,
                                        ambientColor = Color.Black,
                                        spotColor = Color.Black,
                                    )
                                    .clip(SonoraShape.lg),
                            )
                        }

                        PlayerOverlayMode.LYRICS -> {
                            val parsed = remember(song.id, song.lyrics) { LrcParser.parse(song.lyrics) }
                            val hasLyrics = !parsed.isEmpty
                            val lines = remember(parsed) {
                                if (hasLyrics) {
                                    parsed.lines.map { it.text }
                                } else {
                                    listOf(
                                        "No licensed lyrics available for this track.",
                                        "Embedded lyrics are not included with this audio file.",
                                    )
                                }
                            }
                            val activeIndex = if (hasLyrics) {
                                parsed.activeIndex(displayPositionMs.toLong(), safeDurationMs.toLong())
                            } else {
                                -1
                            }
                            val listState = rememberLazyListState()

                            LaunchedEffect(activeIndex, hasLyrics) {
                                if (hasLyrics && activeIndex >= 0) {
                                    listState.animateScrollToItem(
                                        index = (activeIndex + 1).coerceAtLeast(0),
                                        scrollOffset = -120,
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                shape = SonoraShape.xl,
                                color = Color.Black.copy(alpha = 0.34f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 20.dp, vertical = 18.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    item {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = stringResource(R.string.label_lyrics),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            if (hasLyrics) {
                                                Surface(
                                                    shape = SonoraShape.pill,
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                ) {
                                                    Text(
                                                        // Only claim "Synced" when the lyrics carry real LRC timestamps.
                                                        text = if (parsed.isSynced) stringResource(R.string.lyrics_synced) else stringResource(R.string.lyrics_approximate),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    itemsIndexed(lines) { index, line ->
                                        val isActive = hasLyrics && index == activeIndex
                                        val isPast = hasLyrics && index < activeIndex
                                        val lineColor by animateColorAsState(
                                            targetValue = when {
                                                !hasLyrics -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
                                                isActive -> MaterialTheme.colorScheme.primary
                                                isPast -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.42f)
                                                else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f)
                                            },
                                            label = "lyric_color_$index",
                                        )
                                        val lineScale by animateFloatAsState(
                                            targetValue = if (isActive) 1.04f else 0.96f,
                                            animationSpec = spring(dampingRatio = 0.78f),
                                            label = "lyric_scale_$index",
                                        )
                                        val lineTimeMs = if (hasLyrics) parsed.seekTimeFor(index, safeDurationMs.toLong()) else 0L
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(SonoraShape.md)
                                                .background(
                                                    if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                                                    else Color.Transparent
                                                )
                                                .clickable(enabled = hasLyrics, onClickLabel = "jump to this line") {
                                                    onSeek(lineTimeMs)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                        ) {
                                            Text(
                                                text = line,
                                                style = MaterialTheme.typography.headlineMedium.copy(
                                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                                ),
                                                color = lineColor,
                                                textAlign = TextAlign.Start,
                                                modifier = Modifier.graphicsLayer {
                                                    scaleX = lineScale
                                                    scaleY = lineScale
                                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                                },
                                            )
                                        }
                                    }
                                    item { Spacer(Modifier.height(48.dp)) }
                                }
                            }
                        }

                        PlayerOverlayMode.QUEUE -> {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                shape = SonoraShape.xl,
                                color = Color.Black.copy(alpha = 0.28f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                ) {
                                    Text(
                                        text = "Up Next (${playbackState.queue.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    )
                                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                                        itemsIndexed(playbackState.queue, key = { idx, item -> "${item.id}_$idx" }) { idx, item ->
                                            val isCurrent = item.id == song.id
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(SonoraShape.md)
                                                    .background(
                                                        if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                                        else Color.Transparent
                                                    )
                                                    .clickable { onJumpToQueueSong(item) }
                                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                ArtworkImage(
                                                    artworkKey = item.artworkKey,
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(SonoraShape.sm),
                                                )
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = item.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = item.artistName,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                if (!isCurrent) {
                                                    IconButton(onClick = { onRemoveFromQueue(idx) }) {
                                                        Icon(
                                                            Icons.Filled.Close,
                                                            contentDescription = stringResource(R.string.cd_remove),
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // Track Info + Like
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.a11yHeading(),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = song.artistName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(SonoraShape.sm)
                            .clickable {
                                onDismiss()
                                onOpenArtist(song.artistId)
                            }
                            .padding(vertical = 2.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    SourceQualityBadge(
                        label = song.audioQualityLabel,
                        isOffline = song.isOfflineAvailable,
                    )
                }
                IconButton(
                    onClick = onLikeToggle,
                    modifier = Modifier.testTag("now_playing_like"),
                ) {
                    AnimatedLikeIcon(
                        isLiked = isLiked,
                        contentDescription = if (isLiked) stringResource(R.string.cd_unlike) else stringResource(R.string.cd_like),
                        likedTint = MaterialTheme.colorScheme.tertiary,
                        tint = MaterialTheme.colorScheme.onBackground,
                        size = 28.dp,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Scrubber Slider
            Slider(
                value = displayPositionMs.toFloat().coerceIn(0f, safeDurationMs.toFloat()),
                onValueChange = {
                    isDraggingSlider = true
                    dragPositionMs = it
                },
                onValueChangeFinished = {
                    isDraggingSlider = false
                    onSeek(dragPositionMs.toLong())
                },
                valueRange = 0f..safeDurationMs.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White.copy(alpha = 0.9f),
                    inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("now_playing_slider")
                    .semantics {
                        contentDescription = "Seek"
                        stateDescription = "${formatSpokenDuration(displayPositionMs)} of ${formatSpokenDuration(playbackState.durationMs)}"
                    },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics {},
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDuration(displayPositionMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = formatDuration(playbackState.durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(12.dp))

            // Primary Playback Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier
                        .testTag("now_playing_shuffle")
                        .semantics { stateDescription = if (playbackState.shuffleEnabled) "On" else "Off" },
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playbackState.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
                val prevInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onPrevious,
                    interactionSource = prevInteraction,
                    modifier = Modifier
                        .pressScale(prevInteraction, pressedScale = 0.85f)
                        .testTag("now_playing_previous"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_previous),
                        tint = Color.White,
                        modifier = Modifier.size(42.dp),
                    )
                }
                val playInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onPlayPause,
                    shape = CircleShape,
                    color = Color.White,
                    interactionSource = playInteraction,
                    modifier = Modifier
                        .size(76.dp)
                        .pressScale(playInteraction, pressedScale = 0.88f)
                        .testTag("now_playing_play_pause"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedPlayPauseIcon(
                            isPlaying = playbackState.isPlaying,
                            contentDescription = if (playbackState.isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
                            tint = Color.Black,
                            size = 40.dp,
                        )
                    }
                }
                val nextInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = onNext,
                    interactionSource = nextInteraction,
                    modifier = Modifier
                        .pressScale(nextInteraction, pressedScale = 0.85f)
                        .testTag("now_playing_next"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = Color.White,
                        modifier = Modifier.size(42.dp),
                    )
                }
                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier
                        .testTag("now_playing_repeat")
                        .semantics {
                            stateDescription = when (playbackState.repeatMode) {
                                RepeatModeState.OFF -> "Off"
                                RepeatModeState.ALL -> "All"
                                RepeatModeState.ONE -> "One"
                            }
                        },
                ) {
                    Icon(
                        imageVector = if (playbackState.repeatMode == RepeatModeState.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                        contentDescription = "Repeat",
                        tint = if (playbackState.repeatMode != RepeatModeState.OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Secondary Mode Toggles: Lyrics / Queue
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = {
                        mode = if (mode == PlayerOverlayMode.LYRICS) PlayerOverlayMode.ARTWORK else PlayerOverlayMode.LYRICS
                    },
                    shape = SonoraShape.pill,
                    color = if (mode == PlayerOverlayMode.LYRICS) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                    modifier = Modifier
                        .testTag("now_playing_lyrics_toggle")
                        .semantics { selected = mode == PlayerOverlayMode.LYRICS },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Filled.Lyrics,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.label_lyrics),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Surface(
                    onClick = {
                        mode = if (mode == PlayerOverlayMode.QUEUE) PlayerOverlayMode.ARTWORK else PlayerOverlayMode.QUEUE
                    },
                    shape = SonoraShape.pill,
                    color = if (mode == PlayerOverlayMode.QUEUE) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                    modifier = Modifier
                        .testTag("now_playing_queue_toggle")
                        .semantics { selected = mode == PlayerOverlayMode.QUEUE },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Queue",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    }
}

/**
 * Artwork-led backdrop: the cover, hugely enlarged and blurred, under a dark scrim so the whole
 * screen takes on the album's colours. Blur needs Android 12+; older versions get an accent gradient.
 */
@Composable
private fun NowPlayingBackdrop(artworkKey: String, accent: Color) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ArtworkImage(
            artworkKey = artworkKey,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.6f
                    scaleY = 1.6f
                    alpha = 0.85f
                }
                .blur(90.dp),
        )
    } else {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.85f), accent.copy(alpha = 0.35f)))),
        )
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Black.copy(alpha = 0.20f),
                        Color.Black.copy(alpha = 0.45f),
                        Color.Black.copy(alpha = 0.80f),
                    ),
                ),
            ),
    )
}
