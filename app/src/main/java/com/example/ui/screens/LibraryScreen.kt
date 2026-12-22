package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AlbumEntity
import com.example.data.local.ArtistEntity
import com.example.data.local.AudioSourceType
import com.example.data.local.PlaylistSummary
import com.example.data.local.SongEntity
import com.example.playback.PlaybackUiState
import com.example.ui.components.a11yHeading
import com.example.ui.components.ArtworkImage
import com.example.ui.components.TrackRowItem

enum class LibraryFilter(val label: String) {
    ALL("All"),
    PLAYLISTS("Playlists"),
    LIKED("Liked"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    YOUTUBE("YouTube"),
    LOCAL("On device"),
    ;

    /** U10: "what kind of thing" and "where it came from" are shown as two labelled groups. */
    val isSourceFilter: Boolean get() = this == YOUTUBE || this == LOCAL
}

enum class LibrarySort(val label: String) {
    RECENT("Recently Added"),
    ALPHA("A–Z"),
}

@Composable
fun LibraryScreen(
    songs: List<SongEntity>,
    likedSongs: List<SongEntity>,
    likedSongIds: Set<String>,
    playlists: List<PlaylistSummary>,
    albums: List<AlbumEntity>,
    artists: List<ArtistEntity>,
    playbackState: PlaybackUiState,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onImportAudioClick: () -> Unit,
    onLikeToggle: (String) -> Unit,
    onTrackMoreClick: (SongEntity) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    onOpenSettings: (() -> Unit)? = null,
) {
    var selectedFilter by rememberSaveable { mutableStateOf(LibraryFilter.ALL) }
    var sortMode by rememberSaveable { mutableStateOf(LibrarySort.RECENT) }

    val sortedPlaylists = remember(playlists, sortMode) {
        when (sortMode) {
            LibrarySort.RECENT -> playlists.sortedByDescending { it.updatedAt }
            LibrarySort.ALPHA -> playlists.sortedBy { it.name.lowercase() }
        }
    }

    val localSongs = remember(songs, sortMode) {
        val list = songs.filter { it.sourceType == AudioSourceType.LOCAL_IMPORT }
        if (sortMode == LibrarySort.ALPHA) list.sortedBy { it.title.lowercase() }
        else list.sortedByDescending { it.addedAt }
    }

    val savedYouTubeSongs = remember(songs, sortMode) {
        val list = songs.filter { AudioSourceType.isYouTube(it.sourceType) }
        if (sortMode == LibrarySort.ALPHA) list.sortedBy { it.title.lowercase() }
        else list.sortedByDescending { it.addedAt }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Your Library",
                    style = MaterialTheme.typography.displaySmall,
                    modifier = Modifier.a11yHeading().weight(1f),
                )
                IconButton(
                    onClick = onImportAudioClick,
                    modifier = Modifier.testTag("library_import_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AudioFile,
                        contentDescription = stringResource(R.string.cd_import_audio),
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                }
                IconButton(
                    onClick = onCreatePlaylistClick,
                    modifier = Modifier.testTag("library_create_playlist_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.cd_create_playlist),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                if (onOpenSettings != null) {
                    // U7: settings were only reachable from Home; offer them where people manage their music too.
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("library_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Filter chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(LibraryFilter.entries) { filter ->
                    if (filter == LibraryFilter.YOUTUBE) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .padding(horizontal = 4.dp)
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(MaterialTheme.colorScheme.outline),
                            )
                            Text(
                                text = "From",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
        }

        // Sort toggle row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    onClick = {
                        sortMode = if (sortMode == LibrarySort.RECENT) LibrarySort.ALPHA else LibrarySort.RECENT
                    },
                    modifier = Modifier.testTag("library_sort_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Sort,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(sortMode.label)
                }
                Text(
                    text = "${songs.size} tracks",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Liked Songs shortcut card
        if (selectedFilter == LibraryFilter.ALL || selectedFilter == LibraryFilter.PLAYLISTS) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            if (likedSongs.isNotEmpty()) {
                                selectedFilter = LibraryFilter.LIKED
                            }
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.tertiary,
                                            MaterialTheme.colorScheme.primary,
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Favorite, contentDescription = null, tint = Color.White)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Liked Songs", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${likedSongs.size} favorite tracks",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Playlists section
        if (selectedFilter == LibraryFilter.ALL || selectedFilter == LibraryFilter.PLAYLISTS) {
            items(sortedPlaylists, key = { it.id }) { pl ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenPlaylist(pl.id) }
                        .padding(8.dp)
                        .testTag("library_playlist_${pl.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArtworkImage(
                        artworkKey = pl.artworkKey,
                        contentDescription = null,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pl.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Playlist · ${pl.trackCount} tracks",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Liked tracks list
        if (selectedFilter == LibraryFilter.LIKED) {
            if (likedSongs.isEmpty()) {
                item {
                    LibraryEmptyHint(
                        title = "No liked songs yet",
                        body = "Tap the heart icon on any track to save it here for quick replay.",
                    )
                }
            } else {
                items(likedSongs, key = { "liked_${it.id}" }) { song ->
                    Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                        TrackRowItem(
                            song = song,
                            isCurrent = playbackState.currentSong?.id == song.id,
                            isPlaying = playbackState.isPlaying,
                            isLiked = true,
                            onClick = { onPlaySong(song, likedSongs) },
                            onLikeToggle = { onLikeToggle(song.id) },
                            onMoreClick = { onTrackMoreClick(song) },
                        )
                    }
                }
            }
        }

        // Albums
        if (selectedFilter == LibraryFilter.ALBUMS || selectedFilter == LibraryFilter.ALL) {
            if (selectedFilter == LibraryFilter.ALBUMS) {
                items(albums, key = { it.id }) { album ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenAlbum(album.id) }
                            .padding(8.dp)
                            .testTag("library_album_${album.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArtworkImage(
                            artworkKey = album.artworkKey,
                            contentDescription = null,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(album.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Text(
                                "${album.artistName} · ${album.releaseYear} · ${album.genre}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Artists
        if (selectedFilter == LibraryFilter.ARTISTS) {
            items(artists, key = { it.id }) { artist ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenArtist(artist.id) }
                        .padding(8.dp)
                        .testTag("library_artist_${artist.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArtworkImage(
                        artworkKey = artist.artworkKey,
                        contentDescription = null,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(artist.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            artist.monthlyListeners,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Saved YouTube links
        if (selectedFilter == LibraryFilter.YOUTUBE) {
            if (savedYouTubeSongs.isEmpty()) {
                item {
                    LibraryEmptyHint(
                        title = "No saved YouTube songs yet",
                        body = "Open any song in Explore's in-app YouTube browser and tap the bookmark icon to save it here.",
                    )
                }
            } else {
                items(savedYouTubeSongs, key = { "yt_${it.id}" }) { song ->
                    Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                        TrackRowItem(
                            song = song,
                            isCurrent = false,
                            isPlaying = false,
                            isLiked = likedSongIds.contains(song.id),
                            onClick = { onPlaySong(song, savedYouTubeSongs) },
                            onLikeToggle = { onLikeToggle(song.id) },
                            onMoreClick = { onTrackMoreClick(song) },
                        )
                    }
                }
            }
        }

        // Local imported audio
        if (selectedFilter == LibraryFilter.LOCAL) {
            if (localSongs.isEmpty()) {
                item {
                    LibraryEmptyHint(
                        title = "No imported audio files",
                        body = "Import MP3, FLAC, WAV, or M4A tracks from your device using the audio file icon above.",
                    )
                }
            } else {
                items(localSongs, key = { "local_${it.id}" }) { song ->
                    Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                        TrackRowItem(
                            song = song,
                            isCurrent = playbackState.currentSong?.id == song.id,
                            isPlaying = playbackState.isPlaying,
                            isLiked = likedSongIds.contains(song.id),
                            onClick = { onPlaySong(song, localSongs) },
                            onLikeToggle = { onLikeToggle(song.id) },
                            onMoreClick = { onTrackMoreClick(song) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryEmptyHint(title: String, body: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
