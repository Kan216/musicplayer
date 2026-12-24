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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.pressClickable
import com.example.ui.theme.SonoraShape
import com.example.data.local.ArtistEntity
import com.example.data.local.SongEntity
import com.example.playback.PlaybackUiState
import com.example.ui.components.a11yHeading
import com.example.ui.components.ArtworkImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackRowItem

private data class GenreCardData(
    val name: String,
    val startColor: Color,
    val endColor: Color,
)

@Composable
fun ExploreScreen(
    query: String,
    recentYouTubeSearches: List<String>,
    onQueryChange: (String) -> Unit,
    onSearchOnYouTube: (String) -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    songs: List<SongEntity>,
    artists: List<ArtistEntity>,
    likedSongIds: Set<String>,
    playbackState: PlaybackUiState,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onArtistClick: (String) -> Unit,
    onLikeToggle: (String) -> Unit,
    onTrackMoreClick: (SongEntity) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val genres = remember {
        listOf(
            GenreCardData("Synthwave", Color(0xFF0E6B5C), Color(0xFF102A2E)),
            GenreCardData("Lo-Fi Soul", Color(0xFF9C661A), Color(0xFF2E1E0B)),
            GenreCardData("Ambient", Color(0xFF2A4A7C), Color(0xFF111C30)),
            GenreCardData("Electronic", Color(0xFF8C2A4D), Color(0xFF2B101B)),
            GenreCardData("Deep House", Color(0xFF42307C), Color(0xFF1A1432)),
            GenreCardData("Focus", Color(0xFF1E5E4F), Color(0xFF0C241E)),
        )
    }

    // U9: filter after a short pause in typing instead of on every keystroke; clearing is instant.
    var debouncedQuery by remember { mutableStateOf(query) }
    LaunchedEffect(query) {
        if (query.isNotBlank()) delay(180)
        debouncedQuery = query
    }
    val filteredLocal = remember(debouncedQuery, songs) {
        if (debouncedQuery.isBlank()) songs
        else {
            val q = debouncedQuery.trim().lowercase()
            songs.filter {
                it.title.lowercase().contains(q) ||
                    it.artistName.lowercase().contains(q) ||
                    it.albumTitle.lowercase().contains(q) ||
                    it.genre.lowercase().contains(q)
            }
        }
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
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.title_explore),
                    style = MaterialTheme.typography.displaySmall,
                    modifier = Modifier.a11yHeading(),
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text("Search songs, artists, albums, or YouTube…")
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.cd_search))
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_clear_search))
                            }
                        }
                    },
                    singleLine = true,
                    shape = SonoraShape.md,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (query.isNotBlank()) onSearchOnYouTube(query.trim())
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input"),
                )
            }
        }

        // Direct, login-free YouTube search card
        item {
            val trimmed = query.trim()
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .pressClickable(shape = SonoraShape.lg, pressedScale = 0.96f, onClick = {
                        onSearchOnYouTube(trimmed.ifEmpty { "trending music" })
                    })
                    .testTag("explore_youtube_search_card"),
                shape = SonoraShape.lg,
                color = Color.Transparent,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                                    MaterialTheme.colorScheme.surfaceContainer,
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(SonoraShape.md)
                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (trimmed.isNotEmpty()) {
                                "Search \"$trimmed\" on YouTube"
                            } else {
                                "Search YouTube directly"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Opens YouTube inside Sonora — no sign-in or API key required.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                    Button(
                        onClick = { onSearchOnYouTube(trimmed.ifEmpty { "trending music" }) },
                        shape = SonoraShape.pill,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("explore_youtube_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Search")
                    }
                }
            }
        }

        if (query.isBlank() && recentYouTubeSearches.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Recent YouTube Searches",
                        actionLabel = "Clear",
                        onActionClick = onClearRecentSearches,
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(recentYouTubeSearches, key = { "recent_$it" }) { term ->
                            Surface(
                                shape = SonoraShape.pill,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .pressClickable(shape = SonoraShape.pill, pressedScale = 0.96f, onClick = {
                                        onQueryChange(term)
                                        onSearchOnYouTube(term)
                                    })
                                    .testTag("recent_search_chip_$term"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 14.dp, end = 2.dp),
                                ) {
                                    Text(
                                        text = term,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                    )
                                    IconButton(
                                        onClick = { onRemoveRecentSearch(term) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove search",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (query.isNotBlank()) {
            item {
                SectionHeader(title = "Library & Offline Results (${filteredLocal.size})")
            }

            if (filteredLocal.isEmpty()) {
                item {
                    Text(
                        text = "No matching local or bundled tracks for \"$query\". Tap the card above to search YouTube directly.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            } else {
                items(filteredLocal, key = { "search_${it.id}" }) { song ->
                    Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                        TrackRowItem(
                            song = song,
                            isCurrent = playbackState.currentSong?.id == song.id,
                            isPlaying = playbackState.isPlaying,
                            isLiked = likedSongIds.contains(song.id),
                            onClick = { onPlaySong(song, filteredLocal) },
                            onLikeToggle = { onLikeToggle(song.id) },
                            onMoreClick = { onTrackMoreClick(song) },
                        )
                    }
                }
            }
        } else {
            // Browse Genres Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = stringResource(R.string.section_genres))
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        genres.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { genre ->
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 74.dp)
                                            .pressClickable(shape = SonoraShape.md, pressedScale = 0.96f, onClick = { onQueryChange(genre.name) }),
                                        shape = SonoraShape.md,
                                        color = Color.Transparent,
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Brush.linearGradient(listOf(genre.startColor, genre.endColor)))
                                                .padding(14.dp),
                                            contentAlignment = Alignment.BottomStart,
                                        ) {
                                            Text(
                                                text = genre.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Featured Artists
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = stringResource(R.string.section_artists))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(artists, key = { it.id }) { artist ->
                            Column(
                                modifier = Modifier
                                    .width(116.dp)
                                    .pressClickable(shape = SonoraShape.md, pressedScale = 0.96f, onClick = { onArtistClick(artist.id) })
                                    .testTag("explore_artist_${artist.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                ArtworkImage(
                                    artworkKey = artist.artworkKey,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(104.dp)
                                        .clip(CircleShape),
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = artist.monthlyListeners.substringBefore(" monthly"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Trending Songs
            item {
                SectionHeader(title = stringResource(R.string.section_trending))
            }
            items(songs.sortedByDescending { it.playCount }.take(6), key = { "trend_${it.id}" }) { song ->
                Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                    TrackRowItem(
                        song = song,
                        isCurrent = playbackState.currentSong?.id == song.id,
                        isPlaying = playbackState.isPlaying,
                        isLiked = likedSongIds.contains(song.id),
                        onClick = { onPlaySong(song, songs) },
                        onLikeToggle = { onLikeToggle(song.id) },
                        onMoreClick = { onTrackMoreClick(song) },
                    )
                }
            }
        }
    }
}
