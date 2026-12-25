package com.example.ui.screens

import android.content.ClipboardManager
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import android.content.ClipData
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import com.example.ui.components.EmptyState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.pressClickable
import com.example.ui.theme.SonoraShape
import com.example.data.download.DownloadStatus
import com.example.data.download.EngineState
import com.example.data.download.MediaLinks
import com.example.data.download.YtDlpDownload
import com.example.data.download.YtDlpEngineStatus
import com.example.data.local.AudioSourceType
import com.example.data.local.SongEntity
import com.example.playback.PlaybackUiState
import com.example.ui.components.a11yHeading
import com.example.ui.components.ArtworkImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackRowItem
import com.example.ui.components.formatFileSize

private enum class OfflineFilter(val label: String) {
    ALL("All"),
    YOUTUBE("YouTube"),
    IMPORTED("Imported"),
    BUNDLED("Bundled"),
}

@Composable
fun DownloadsScreen(
    songs: List<SongEntity>,
    likedSongIds: Set<String>,
    playbackState: PlaybackUiState,
    downloads: List<YtDlpDownload>,
    engineStatus: YtDlpEngineStatus,
    onDownloadLink: (String) -> Boolean,
    onCancelDownload: (String) -> Unit,
    onRetryDownload: (String) -> Unit,
    onDismissDownload: (String) -> Unit,
    onClearFinishedDownloads: () -> Unit,
    onPlayDownloaded: (songId: String) -> Unit,
    onUpdateYtDlp: () -> Unit,
    onBrowseYouTube: () -> Unit,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onImportAudioClick: () -> Unit,
    onPrepareAllOfflineClick: () -> Unit,
    onRemoveOfflineTrack: (SongEntity) -> Unit,
    onLikeToggle: (String) -> Unit,
    onTrackMoreClick: (SongEntity) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val offlineSongs = remember(songs) {
        songs.filter { it.isOfflineAvailable }.sortedByDescending { it.addedAt }
    }
    var filter by rememberSaveable { mutableStateOf(OfflineFilter.ALL) }
    val visibleSongs = remember(offlineSongs, filter) {
        when (filter) {
            OfflineFilter.ALL -> offlineSongs
            OfflineFilter.YOUTUBE -> offlineSongs.filter { it.sourceType == AudioSourceType.YOUTUBE_DOWNLOAD }
            OfflineFilter.IMPORTED -> offlineSongs.filter { it.sourceType == AudioSourceType.LOCAL_IMPORT }
            OfflineFilter.BUNDLED -> offlineSongs.filter { it.sourceType == AudioSourceType.SAMPLE }
        }
    }
    val youTubeBytes = remember(offlineSongs) {
        offlineSongs.filter { it.sourceType == AudioSourceType.YOUTUBE_DOWNLOAD }.sumOf { it.fileSizeBytes }
    }
    val importedBytes = remember(offlineSongs) {
        offlineSongs.filter { it.sourceType == AudioSourceType.LOCAL_IMPORT }.sumOf { it.fileSizeBytes }
    }
    val totalBytes = remember(offlineSongs) { offlineSongs.sumOf { it.fileSizeBytes } }
    val sampleBytes = (totalBytes - importedBytes - youTubeBytes).coerceAtLeast(0L)
    val hasFinished = downloads.any { !it.status.isActive }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(text = stringResource(R.string.title_downloads), style = MaterialTheme.typography.displaySmall, modifier = Modifier.a11yHeading())
                Text(
                    text = "${offlineSongs.size} tracks ready offline · ${formatFileSize(totalBytes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            YouTubeDownloaderCard(
                engineStatus = engineStatus,
                onDownloadLink = onDownloadLink,
                onUpdateYtDlp = onUpdateYtDlp,
                onBrowseYouTube = onBrowseYouTube,
            )
        }

        if (downloads.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Download queue",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.a11yHeading().weight(1f),
                    )
                    if (hasFinished) {
                        TextButton(
                            onClick = onClearFinishedDownloads,
                            modifier = Modifier.testTag("downloads_clear_finished"),
                        ) { Text("Clear finished") }
                    }
                }
            }
            items(downloads, key = { "task_${it.id}" }) { task ->
                DownloadTaskRow(
                    task = task,
                    onCancel = { onCancelDownload(task.id) },
                    onRetry = { onRetryDownload(task.id) },
                    onDismiss = { onDismissDownload(task.id) },
                    onPlay = { task.songId?.let(onPlayDownloaded) },
                    // New downloads slide in; dismissed ones fade out and the list closes the gap smoothly.
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 20.dp),
                )
            }
        }

        item {
            StorageCard(
                totalBytes = totalBytes,
                sampleBytes = sampleBytes,
                importedBytes = importedBytes,
                youTubeBytes = youTubeBytes,
                onImportAudioClick = onImportAudioClick,
                onPrepareAllOfflineClick = onPrepareAllOfflineClick,
            )
        }

        item { ResponsibleUseNotice() }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "On this device")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(OfflineFilter.entries) { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { filter = option },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("offline_filter_${option.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        if (visibleSongs.isEmpty()) {
            item {
                EmptyOfflineState(filter = filter)
            }
        } else {
            items(visibleSongs, key = { "offline_${it.id}" }) { song ->
                Box(modifier = Modifier.animateItem().padding(horizontal = 8.dp)) {
                    TrackRowItem(
                        song = song,
                        isCurrent = playbackState.currentSong?.id == song.id,
                        isPlaying = playbackState.isPlaying,
                        isLiked = likedSongIds.contains(song.id),
                        onClick = { onPlaySong(song, visibleSongs) },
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
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun YouTubeDownloaderCard(
    engineStatus: YtDlpEngineStatus,
    onDownloadLink: (String) -> Boolean,
    onUpdateYtDlp: () -> Unit,
    onBrowseYouTube: () -> Unit,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var link by rememberSaveable { mutableStateOf("") }
    val normalized = remember(link) { MediaLinks.normalize(link) }
    val showInvalid = link.isNotBlank() && normalized == null

    fun submit() {
        if (normalized == null) return
        if (onDownloadLink(link)) {
            link = ""
            focusManager.clearFocus()
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = SonoraShape.xl,
        color = Color.Transparent,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            MaterialTheme.colorScheme.surfaceContainer,
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(SonoraShape.md)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Download from YouTube", style = MaterialTheme.typography.titleMedium)
                    EngineStatusLine(engineStatus)
                }
            }

            OutlinedTextField(
                value = link,
                onValueChange = { link = it },
                placeholder = { Text("Paste a YouTube link") },
                singleLine = true,
                isError = showInvalid,
                supportingText = if (showInvalid) {
                    { Text("That doesn't look like a link yet") }
                } else null,
                shape = SonoraShape.md,
                leadingIcon = {
                    Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(20.dp))
                },
                trailingIcon = {
                    if (link.isEmpty()) {
                        IconButton(
                            onClick = {
                                readClipboardText(context)?.let { clip ->
                                    link = MediaLinks.extractFirstUrl(clip) ?: clip.trim()
                                }
                            },
                            modifier = Modifier.testTag("downloads_paste_button"),
                        ) {
                            Icon(Icons.Filled.ContentPaste, contentDescription = stringResource(R.string.cd_paste))
                        }
                    } else {
                        IconButton(onClick = { link = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_clear_search))
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { submit() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.6f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.6f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("downloads_link_input"),
            )

            // A6: at large font sizes side-by-side buttons break words mid-way, so stack them.
            val stacked = LocalDensity.current.fontScale >= 1.3f
            val downloadButton: @Composable (Modifier) -> Unit = { m ->
                Button(
                    onClick = ::submit,
                    enabled = normalized != null && engineStatus.state != EngineState.ERROR,
                    modifier = m.testTag("downloads_download_button"),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Download", maxLines = 1)
                }
            }
            val browseButton: @Composable (Modifier) -> Unit = { m ->
                OutlinedButton(
                    onClick = onBrowseYouTube,
                    modifier = m.testTag("downloads_browse_button"),
                ) {
                    Icon(Icons.Filled.TravelExplore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Browse", maxLines = 1)
                }
            }
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    downloadButton(Modifier.fillMaxWidth())
                    browseButton(Modifier.fillMaxWidth())
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    downloadButton(Modifier.weight(1f))
                    browseButton(Modifier.weight(1f))
                }
            }

            val tip: @Composable (Modifier) -> Unit = { m ->
                Text(
                    text = "Tip: tap Share → Sonora in the YouTube app",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = m,
                )
            }
            val updateButton: @Composable () -> Unit = {
                TextButton(
                    onClick = onUpdateYtDlp,
                    enabled = engineStatus.state == EngineState.READY,
                    modifier = Modifier.testTag("downloads_update_ytdlp"),
                ) {
                    Icon(Icons.Filled.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Update yt-dlp", style = MaterialTheme.typography.labelMedium)
                }
            }
            if (stacked) {
                Column {
                    tip(Modifier)
                    updateButton()
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    tip(Modifier.weight(1f))
                    updateButton()
                }
            }
        }
    }
}

@Composable
private fun EngineStatusLine(status: YtDlpEngineStatus) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        when (status.state) {
            EngineState.IDLE, EngineState.INITIALIZING, EngineState.UPDATING -> CircularProgressIndicator(
                modifier = Modifier.size(10.dp),
                strokeWidth = 1.5.dp,
                color = MaterialTheme.colorScheme.secondary,
            )
            EngineState.READY -> Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            EngineState.ERROR -> Icon(
                Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(12.dp),
            )
        }
        val text = when (status.state) {
            EngineState.READY -> "yt-dlp ${status.version ?: ""}".trim() + " · ready"
            EngineState.ERROR -> status.message ?: "yt-dlp unavailable"
            else -> status.message ?: "Preparing yt-dlp…"
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (status.state == EngineState.ERROR) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DownloadTaskRow(
    task: YtDlpDownload,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(targetValue = task.progress.coerceIn(0f, 1f), label = "dl_progress")
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("download_task_${task.id}"),
        shape = SonoraShape.md,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onPlay,
        enabled = task.status == DownloadStatus.COMPLETED && task.songId != null,
    ) {
        Column(modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(SonoraShape.sm),
                ) {
                    ArtworkImage(
                        artworkKey = task.thumbnailUrl ?: "img_album_pulse",
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                    )
                    if (task.status == DownloadStatus.COMPLETED) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = statusText(task),
                        style = MaterialTheme.typography.bodySmall,
                        color = when (task.status) {
                            DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
                            DownloadStatus.COMPLETED -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                when (task.status) {
                    DownloadStatus.FAILED, DownloadStatus.CANCELED -> {
                        IconButton(onClick = onRetry, modifier = Modifier.testTag("retry_${task.id}")) {
                            Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.cd_retry_download))
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_dismiss),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    DownloadStatus.COMPLETED -> {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(20.dp),
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_dismiss),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    else -> IconButton(onClick = onCancel, modifier = Modifier.testTag("cancel_${task.id}")) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_cancel_download),
                        )
                    }
                }
            }
            if (task.status == DownloadStatus.FAILED && task.errorDetails != null) {
                var showDetails by rememberSaveable(task.id) { mutableStateOf(false) }
                TextButton(
                    onClick = { showDetails = true },
                    modifier = Modifier
                        .padding(start = 48.dp)
                        .testTag("details_${task.id}"),
                ) { Text(stringResource(R.string.download_details)) }
                if (showDetails) {
                    DownloadDetailsDialog(details = task.errorDetails, onDismiss = { showDetails = false })
                }
            }
            AnimatedVisibility(visible = task.status.isActive) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    val trackColor = Color.White.copy(alpha = 0.08f)
                    val modifierBar = Modifier
                        .fillMaxWidth()
                        .padding(end = 10.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                    if (task.status == DownloadStatus.DOWNLOADING && task.progress >= 0f) {
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = modifierBar,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = trackColor,
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = modifierBar,
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = trackColor,
                        )
                    }
                }
            }
        }
    }
}

/** Shows what yt-dlp reported for every attempt, with a button to copy it for a bug report. */
@Composable
private fun DownloadDetailsDialog(details: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.download_details_title), style = MaterialTheme.typography.titleLarge) },
        text = {
            SelectionContainer(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(details, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("SONORA download error", details))
                    onDismiss()
                },
            ) { Text(stringResource(R.string.action_copy)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

private fun statusText(task: YtDlpDownload): String {
    val artist = task.artist?.let { "$it · " }.orEmpty()
    if (task.waitingForNetwork && task.status.isActive) return "${artist}Waiting for internet…"
    return when (task.status) {
        DownloadStatus.QUEUED -> "${artist}Waiting to start…"
        DownloadStatus.FETCHING_INFO -> "${artist}Reading video info…"
        DownloadStatus.DOWNLOADING -> {
            val pct = (task.progress.coerceIn(0f, 1f) * 100).toInt()
            val eta = if (task.etaSeconds > 0) " · ${formatEta(task.etaSeconds)} left" else ""
            if (task.attempt > 1 && task.progress < 0f) "${artist}YouTube refused, trying another way (${task.attempt})…"
            else "$artist$pct%$eta"
        }
        DownloadStatus.SAVING -> "${artist}Saving to library…"
        DownloadStatus.COMPLETED -> "${artist}Ready offline · tap to play"
        DownloadStatus.FAILED -> task.error ?: "Download failed"
        DownloadStatus.CANCELED -> "Canceled"
    }
}

private fun formatEta(seconds: Long): String =
    if (seconds >= 60) "${seconds / 60}m ${seconds % 60}s" else "${seconds}s"

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorageCard(
    totalBytes: Long,
    sampleBytes: Long,
    importedBytes: Long,
    youTubeBytes: Long,
    onImportAudioClick: () -> Unit,
    onPrepareAllOfflineClick: () -> Unit,
) {
    val gaugeMax = totalBytes.coerceAtLeast(25L * 1024L * 1024L).toFloat()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = SonoraShape.lg,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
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
                Text("Offline storage", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (totalBytes > 0L) formatFileSize(totalBytes) else "0 KB",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f)),
            ) {
                val segments = listOf(
                    youTubeBytes to MaterialTheme.colorScheme.primary,
                    importedBytes to MaterialTheme.colorScheme.secondary,
                    sampleBytes to MaterialTheme.colorScheme.tertiary,
                )
                // Each segment's width is relative to the space remaining after the previous ones.
                var remaining = 1f
                segments.forEach { (bytes, color) ->
                    val frac = (bytes / gaugeMax).coerceIn(0f, remaining)
                    if (frac > 0f && remaining > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(frac)
                                .height(10.dp)
                                .background(color),
                        )
                        remaining -= frac
                    }
                }
                if (remaining > 0f) Spacer(Modifier.weight(remaining))
            }

            // Wraps onto a second line instead of squeezing labels into one-letter columns.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LegendDot(MaterialTheme.colorScheme.primary, "YouTube ${legendSize(youTubeBytes)}")
                LegendDot(MaterialTheme.colorScheme.secondary, "Imported ${legendSize(importedBytes)}")
                LegendDot(MaterialTheme.colorScheme.tertiary, "Bundled ${legendSize(sampleBytes)}")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onImportAudioClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("downloads_import_button"),
                ) {
                    Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import files")
                }
                OutlinedButton(
                    onClick = onPrepareAllOfflineClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("downloads_prepare_button"),
                ) {
                    Icon(Icons.Filled.DownloadDone, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cache bundled")
                }
            }
        }
    }
}

@Composable
private fun ResponsibleUseNotice() {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .pressClickable(shape = SonoraShape.md, pressedScale = 0.97f, onClick = { expanded = !expanded })
            .animateContentSize(),
        shape = SonoraShape.md,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.offline_notice_title),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (expanded) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.offline_notice_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyOfflineState(filter: OfflineFilter) {
    EmptyState(
        icon = Icons.Filled.CloudDone,
        title = when (filter) {
            OfflineFilter.YOUTUBE -> stringResource(R.string.empty_offline_youtube_title)
            OfflineFilter.IMPORTED -> stringResource(R.string.empty_offline_imported_title)
            OfflineFilter.BUNDLED -> stringResource(R.string.empty_offline_bundled_title)
            OfflineFilter.ALL -> stringResource(R.string.empty_offline_all_title)
        },
        body = when (filter) {
            OfflineFilter.YOUTUBE -> stringResource(R.string.empty_offline_youtube_body)
            OfflineFilter.IMPORTED -> stringResource(R.string.empty_offline_imported_body)
            OfflineFilter.BUNDLED -> "Tap \"Cache bundled\" to store the sample tracks."
            OfflineFilter.ALL -> stringResource(R.string.empty_offline_all_body)
        },
    )
}

/** Storage amounts always read as sizes here ("0 MB"), never as the streaming placeholder. */
private fun legendSize(bytes: Long): String = if (bytes <= 0L) "0 MB" else formatFileSize(bytes)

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

private fun readClipboardText(context: Context): String? {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return null
    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()?.takeIf { it.isNotBlank() }
}
