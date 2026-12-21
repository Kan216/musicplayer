package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AudioSourceType
import com.example.data.local.SongEntity
import com.example.playback.PlaybackUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackRowItem
import com.example.ui.components.formatFileSize

@Composable
fun DownloadsScreen(
    songs: List<SongEntity>,
    likedSongIds: Set<String>,
    playbackState: PlaybackUiState,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onImportAudioClick: () -> Unit,
    onPrepareAllOfflineClick: () -> Unit,
    onRemoveOfflineTrack: (SongEntity) -> Unit,
    onLikeToggle: (String) -> Unit,
    onTrackMoreClick: (SongEntity) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val offlineSongs = remember(songs) { songs.filter { it.isOfflineAvailable } }
    val totalBytes = remember(offlineSongs) { offlineSongs.sumOf { it.fileSizeBytes } }
    val importedBytes = remember(offlineSongs) {
        offlineSongs.filter { it.sourceType == AudioSourceType.LOCAL_IMPORT }.sumOf { it.fileSizeBytes }
    }
    val sampleBytes = (totalBytes - importedBytes).coerceAtLeast(0L)
    val maxGaugeBytes = (totalBytes.coerceAtLeast(25L * 1024L * 1024L)).toFloat()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Text(
                text = "Downloads",
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        // Offline Storage Overview Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.08f)),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("Offline Storage", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${offlineSongs.size} tracks ready without internet",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = if (totalBytes > 0L) formatFileSize(totalBytes) else "0 KB",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    // Segmented storage bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f)),
                    ) {
                        val sampleFrac = (sampleBytes / maxGaugeBytes).coerceIn(0f, 1f)
                        val importedFrac = (importedBytes / maxGaugeBytes).coerceIn(0f, 1f - sampleFrac)
                        if (sampleFrac > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(sampleFrac)
                                    .height(10.dp)
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                        }
                        if (importedFrac > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(importedFrac)
                                    .height(10.dp)
                                    .background(MaterialTheme.colorScheme.secondary),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        LegendDot(MaterialTheme.colorScheme.primary, "Bundled (${formatFileSize(sampleBytes)})")
                        LegendDot(MaterialTheme.colorScheme.secondary, "Imported (${formatFileSize(importedBytes)})")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onImportAudioClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("downloads_import_button"),
                        ) {
                            Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import Audio")
                        }
                        OutlinedButton(
                            onClick = onPrepareAllOfflineClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("downloads_prepare_button"),
                        ) {
                            Icon(Icons.Filled.DownloadDone, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Cache All")
                        }
                    }
                }
            }
        }

        // Policy / Authorized Source Info Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.06f)),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = stringResource(R.string.offline_notice_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = stringResource(R.string.offline_notice_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Offline Available Tracks (${offlineSongs.size})")
        }

        if (offlineSongs.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Filled.CloudDone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp),
                    )
                    Text("No offline tracks stored yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Import your own MP3, FLAC, WAV, or M4A files or cache bundled tracks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(offlineSongs, key = { "offline_${it.id}" }) { song ->
                Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                    TrackRowItem(
                        song = song,
                        isCurrent = playbackState.currentSong?.id == song.id,
                        isPlaying = playbackState.isPlaying,
                        isLiked = likedSongIds.contains(song.id),
                        onClick = { onPlaySong(song, offlineSongs) },
                        onLikeToggle = { onLikeToggle(song.id) },
                        onMoreClick = { onTrackMoreClick(song) },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (song.fileSizeBytes > 0L) formatFileSize(song.fileSizeBytes) else "Ready",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                IconButton(
                                    onClick = { onRemoveOfflineTrack(song) },
                                    modifier = Modifier.testTag("remove_offline_${song.id}"),
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_remove),
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
