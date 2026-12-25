package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import com.example.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AudioSourceType
import com.example.ui.theme.SonoraShape
import com.example.data.local.PlaylistSummary
import com.example.data.local.SongEntity
import com.example.data.preferences.UserPreferences

@Composable
fun CreateEditPlaylistDialog(
    title: String,
    initialName: String = "",
    initialDescription: String = "",
    confirmLabel: String = "Save",
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_desc_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim(), description.trim()) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("playlist_confirm_button"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsSheet(
    song: SongEntity,
    isLiked: Boolean,
    playlists: List<PlaylistSummary>,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: (String) -> Unit,
    onCreatePlaylistAndAdd: () -> Unit,
    onOpenYouTube: ((String) -> Unit)? = null,
    onRemoveOffline: (() -> Unit)? = null,
    onDownloadAudio: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showPlaylists by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtworkImage(
                    artworkKey = song.artworkKey,
                    contentDescription = null,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(SonoraShape.md),
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${song.artistName} · ${song.albumTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    SourceQualityBadge(
                        label = song.audioQualityLabel,
                        isOffline = song.isOfflineAvailable,
                        isYouTube = song.sourceType == AudioSourceType.YOUTUBE_DISCOVERY,
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            if (!showPlaylists) {
                SheetActionRow(
                    icon = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    label = if (isLiked) "Remove from Liked Songs" else "Add to Liked Songs",
                    onClick = {
                        onToggleLike()
                        onDismiss()
                    },
                )
                if (song.sourceType != AudioSourceType.YOUTUBE_DISCOVERY) {
                    SheetActionRow(
                        icon = Icons.AutoMirrored.Filled.QueueMusic,
                        label = "Add to Play Queue",
                        onClick = {
                            onAddToQueue()
                            onDismiss()
                        },
                    )
                } else {
                    if (song.remoteVideoId != null && onDownloadAudio != null) {
                        SheetActionRow(
                            icon = Icons.Filled.Download,
                            label = "Download Audio for Offline",
                            onClick = {
                                onDownloadAudio()
                                onDismiss()
                            },
                        )
                    }
                    if (song.remoteVideoId != null && onOpenYouTube != null) {
                        SheetActionRow(
                            icon = Icons.Filled.OpenInNew,
                            label = "Watch / Listen on YouTube",
                            onClick = {
                                onOpenYouTube(song.remoteVideoId)
                                onDismiss()
                            },
                        )
                    }
                }
                SheetActionRow(
                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                    label = "Add to Playlist",
                    onClick = { showPlaylists = true },
                )
                if (onRemoveOffline != null && song.isOfflineAvailable) {
                    SheetActionRow(
                        icon = Icons.Filled.DeleteOutline,
                        label = when (song.sourceType) {
                            AudioSourceType.LOCAL_IMPORT -> "Remove Imported Track"
                            AudioSourceType.YOUTUBE_DOWNLOAD -> "Delete Downloaded Audio"
                            else -> "Remove Offline Copy"
                        },
                        isDestructive = true,
                        onClick = {
                            onRemoveOffline()
                            onDismiss()
                        },
                    )
                }
            } else {
                Text(
                    text = "Choose a playlist",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
                SheetActionRow(
                    icon = Icons.Filled.Add,
                    label = "Create New Playlist",
                    onClick = {
                        onDismiss()
                        onCreatePlaylistAndAdd()
                    },
                )
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(playlists, key = { it.id }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAddToPlaylist(pl.id)
                                    onDismiss()
                                }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ArtworkImage(
                                artworkKey = pl.artworkKey,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(SonoraShape.sm),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text(
                                    "${pl.trackCount} tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    preferences: UserPreferences,
    onDismiss: () -> Unit,
    onToggleGapless: (Boolean) -> Unit,
    onToggleAutoResume: (Boolean) -> Unit,
    onSelectQuality: (String) -> Unit,
    onToggleHighContrast: (Boolean) -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(text = stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.a11yHeading())

            SettingSwitchRow(
                title = stringResource(R.string.settings_gapless),
                subtitle = stringResource(R.string.settings_gapless_desc),
                checked = preferences.gaplessPlayback,
                onCheckedChange = onToggleGapless,
                testTag = "settings_gapless_switch",
            )

            SettingSwitchRow(
                title = stringResource(R.string.settings_headset),
                subtitle = stringResource(R.string.settings_headset_desc),
                checked = preferences.autoResumeOnHeadset,
                onCheckedChange = onToggleAutoResume,
                testTag = "settings_headset_switch",
            )

            SettingSwitchRow(
                title = stringResource(R.string.settings_high_contrast),
                subtitle = stringResource(R.string.settings_high_contrast_desc),
                checked = preferences.highContrast,
                onCheckedChange = onToggleHighContrast,
                testTag = "settings_high_contrast_switch",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(stringResource(R.string.settings_offline_format), style = MaterialTheme.typography.titleSmall)
            listOf("Lossless", "High (320 kbps)", "Balanced (160 kbps)").forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SonoraShape.sm)
                        .clickable { onSelectQuality(option) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = preferences.audioQuality == option,
                        onClick = { onSelectQuality(option) },
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(option, style = MaterialTheme.typography.bodyLarge)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Direct YouTube search active — no sign-in or API key required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Whole row toggles the switch, and TalkBack reads title, subtitle and state as one control. */
@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SonoraShape.sm)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}
