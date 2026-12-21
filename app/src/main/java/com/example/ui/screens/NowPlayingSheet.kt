package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.data.local.SongEntity
import com.example.playback.PlaybackUiState
import com.example.playback.RepeatModeState
import com.example.ui.components.a11yHeading
import com.example.ui.components.formatSpokenDuration
import com.example.ui.components.ArtworkImage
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
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.72f),
                        MaterialTheme.colorScheme.surfaceContainerLow,
                        MaterialTheme.colorScheme.background,
                    )
                )
            )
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
                        .clip(RoundedCornerShape(10.dp))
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
                when (mode) {
                    PlayerOverlayMode.ARTWORK -> {
                        var totalDrag = remember { 0f }
                        ArtworkImage(
                            artworkKey = song.artworkKey,
                            contentDescription = "Artwork for ${song.albumTitle}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .shadow(24.dp, RoundedCornerShape(28.dp))
                                .clip(RoundedCornerShape(28.dp))
                                .pointerInput(song.id) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { totalDrag = 0f },
                                        onDragEnd = {
                                            if (totalDrag < -120f) onNext()
                                            else if (totalDrag > 120f) onPrevious()
                                            totalDrag = 0f
                                        },
                                        onHorizontalDrag = { _, dragAmount ->
                                            totalDrag += dragAmount
                                        },
                                    )
                                },
                        )
                    }

                    PlayerOverlayMode.LYRICS -> {
                        val hasLyrics = song.lyrics.isNotBlank()
                        val lines = remember(song.id, song.lyrics) {
                            if (hasLyrics) {
                                song.lyrics.lines().filter { it.isNotBlank() }
                            } else {
                                listOf(
                                    "No licensed lyrics available for this track.",
                                    "Embedded lyrics are not included with this audio file.",
                                )
                            }
                        }
                        val progressFraction = (displayPositionMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 0.9999f)
                        val activeIndex = if (hasLyrics && lines.isNotEmpty()) {
                            (progressFraction * lines.size).toInt().coerceIn(0, lines.lastIndex)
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
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Black.copy(alpha = 0.34f),
                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.1f)),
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
                                            text = "Lyrics",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        if (hasLyrics) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                            ) {
                                                Text(
                                                    // Line timing is estimated from playback progress (no .lrc timestamps yet),
                                                    // so don't claim the lyrics are synced.
                                                    text = "Approximate timing",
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
                                    val lineTimeMs = if (hasLyrics && lines.isNotEmpty()) {
                                        ((index.toFloat() / lines.size.toFloat()) * safeDurationMs).toLong()
                                    } else {
                                        0L
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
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
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Black.copy(alpha = 0.28f),
                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.1f)),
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
                                                .clip(RoundedCornerShape(12.dp))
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
                                                    .clip(RoundedCornerShape(8.dp)),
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
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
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
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isLiked) stringResource(R.string.cd_unlike) else stringResource(R.string.cd_like),
                        tint = if (isLiked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(28.dp),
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
                    thumbColor = MaterialTheme.colorScheme.onBackground,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f),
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
                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier.testTag("now_playing_previous"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_previous),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Surface(
                    onClick = onPlayPause,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("now_playing_play_pause"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("now_playing_next"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(36.dp),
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
                    shape = RoundedCornerShape(50),
                    color = if (mode == PlayerOverlayMode.LYRICS) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.08f),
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
                            tint = if (mode == PlayerOverlayMode.LYRICS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Lyrics",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (mode == PlayerOverlayMode.LYRICS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Surface(
                    onClick = {
                        mode = if (mode == PlayerOverlayMode.QUEUE) PlayerOverlayMode.ARTWORK else PlayerOverlayMode.QUEUE
                    },
                    shape = RoundedCornerShape(50),
                    color = if (mode == PlayerOverlayMode.QUEUE) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.08f),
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
                            tint = if (mode == PlayerOverlayMode.QUEUE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Queue",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (mode == PlayerOverlayMode.QUEUE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
