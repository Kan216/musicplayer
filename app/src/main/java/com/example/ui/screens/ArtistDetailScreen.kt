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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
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
import com.example.data.local.ArtistEntity
import com.example.data.local.SongEntity
import com.example.playback.PlaybackUiState
import com.example.ui.components.a11yHeading
import com.example.ui.components.ArtworkImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackRowItem
import com.example.ui.components.resolveArtworkAccent

@Composable
fun ArtistDetailScreen(
    artist: ArtistEntity,
    albums: List<AlbumEntity>,
    songs: List<SongEntity>,
    likedSongIds: Set<String>,
    playbackState: PlaybackUiState,
    onBack: () -> Unit,
    onAlbumClick: (String) -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onPlaySong: (SongEntity) -> Unit,
    onLikeToggle: (String) -> Unit,
    onTrackMoreClick: (SongEntity) -> Unit,
    contentPadding: PaddingValues,
) {
    BackHandler(onBack = onBack)
    val accent = resolveArtworkAccent(artist.artworkKey)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.65f), Color.Transparent)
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
                        modifier = Modifier.testTag("artist_detail_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                }
                ArtworkImage(
                    artworkKey = artist.artworkKey,
                    contentDescription = null,
                    modifier = Modifier
                        .size(164.dp)
                        .shadow(20.dp, CircleShape)
                        .clip(CircleShape),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = artist.name,
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.a11yHeading(),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = artist.monthlyListeners,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = artist.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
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
                            .testTag("artist_detail_play"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Play")
                    }
                    OutlinedButton(
                        onClick = { onPlayAll(true) },
                        enabled = songs.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("artist_detail_shuffle"),
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle")
                    }
                }
            }
        }

        if (songs.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Popular Tracks")
                    Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                        songs.sortedByDescending { it.playCount }.forEachIndexed { index, song ->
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
        }

        if (albums.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "Discography")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(albums, key = { it.id }) { album ->
                            Column(
                                modifier = Modifier
                                    .width(152.dp)
                                    .pressClickable(shape = SonoraShape.md, pressedScale = 0.97f, onClick = { onAlbumClick(album.id) })
                                    .testTag("artist_album_${album.id}"),
                            ) {
                                ArtworkImage(
                                    artworkKey = album.artworkKey,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(152.dp)
                                        .clip(SonoraShape.md),
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = album.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${album.releaseYear} · ${album.genre}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
