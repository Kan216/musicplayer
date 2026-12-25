package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.pressClickable
import com.example.ui.theme.SonoraShape
import com.example.data.local.AlbumEntity
import com.example.data.local.SongEntity
import com.example.playback.PlaybackUiState
import com.example.ui.components.a11yHeading
import com.example.ui.components.ArtworkImage
import com.example.ui.components.TrackRowItem
import com.example.ui.components.formatDuration
import com.example.ui.components.resolveArtworkAccent

@Composable
fun AlbumDetailScreen(
    album: AlbumEntity,
    songs: List<SongEntity>,
    likedSongIds: Set<String>,
    playbackState: PlaybackUiState,
    onBack: () -> Unit,
    onArtistClick: (String) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onPlaySong: (SongEntity) -> Unit,
    onLikeToggle: (String) -> Unit,
    onTrackMoreClick: (SongEntity) -> Unit,
    contentPadding: PaddingValues,
) {
    BackHandler(onBack = onBack)
    val accent = resolveArtworkAccent(album.artworkKey)
    val totalDurationMs = remember(songs) { songs.sumOf { it.durationMs } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.62f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("album_detail_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                ArtworkImage(
                    artworkKey = album.artworkKey,
                    contentDescription = null,
                    modifier = Modifier
                        .size(208.dp)
                        .shadow(20.dp, SonoraShape.xl)
                        .clip(SonoraShape.xl),
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = album.genre.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = album.title,
                    style = MaterialTheme.typography.headlineLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.a11yHeading(),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = album.artistName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .pressClickable(shape = SonoraShape.pill, pressedScale = 0.97f, onClick = { onArtistClick(album.artistId) })
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("album_detail_artist_link"),
                )
                Text(
                    text = "${album.releaseYear} · ${songs.size} tracks · ${formatDuration(totalDurationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = { onPlayAll(false) },
                        enabled = songs.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("album_detail_play"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Play Album")
                    }
                    OutlinedButton(
                        onClick = { onPlayAll(true) },
                        enabled = songs.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("album_detail_shuffle"),
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle")
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        itemsIndexed(songs, key = { _, song -> "album_${song.id}" }) { index, song ->
            Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                TrackRowItem(
                    song = song,
                    rank = index + 1,
                    isCurrent = playbackState.currentSong?.id == song.id,
                    isPlaying = playbackState.isPlaying,
                    isLiked = likedSongIds.contains(song.id),
                    onClick = { onPlaySong(song) },
                    onLikeToggle = { onLikeToggle(song.id) },
                    onMoreClick = { onTrackMoreClick(song) },
                )
            }
        }
    }
}
