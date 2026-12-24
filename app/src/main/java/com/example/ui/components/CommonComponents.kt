package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.ui.theme.SonoraSpacing
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.filled.Download
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.SonoraShape
import com.example.data.local.AudioSourceType
import com.example.data.local.SongEntity
import java.util.Locale

fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "Stream / On-demand"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
        else -> "$bytes B"
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .a11yHeading(),
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(SonoraShape.pill)
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

/**
 * Shared empty state (Phase 3): icon, title, one-line guidance and an optional action, so every
 * list explains what goes there and how to fill it.
 */
@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.gutter),
        shape = SonoraShape.lg,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(SonoraSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(36.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}

@Composable
fun SourceQualityBadge(
    label: String,
    isOffline: Boolean,
    isYouTube: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val bgColor = when {
        isYouTube -> MaterialTheme.colorScheme.tertiaryContainer
        isOffline -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fgColor = when {
        isYouTube -> MaterialTheme.colorScheme.tertiary
        isOffline -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        color = bgColor,
        shape = SonoraShape.xs,
        border = BorderStroke(0.5.dp, fgColor.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (isOffline && !isYouTube) {
                Icon(
                    imageVector = Icons.Filled.CloudOff,
                    contentDescription = stringResource(R.string.cd_offline_available),
                    tint = fgColor,
                    modifier = Modifier.size(10.dp),
                )
            } else if (isYouTube) {
                Icon(
                    imageVector = Icons.Filled.OpenInNew,
                    contentDescription = stringResource(R.string.cd_online_only),
                    tint = fgColor,
                    modifier = Modifier.size(10.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
                maxLines = 1,
            )
        }
    }
}

/** Row-level actions provided once by the app shell so every track list can offer them. */
data class TrackRowActions(
    val onDownload: ((SongEntity) -> Unit)? = null,
    val downloadingVideoIds: Set<String> = emptySet(),
)

val LocalTrackRowActions = staticCompositionLocalOf { TrackRowActions() }

@Composable
fun TrackRowItem(
    song: SongEntity,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    onClick: () -> Unit,
    onLikeToggle: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    rank: Int? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val isYouTube = song.sourceType == AudioSourceType.YOUTUBE_DISCOVERY
    val likeLabel = if (isLiked) stringResource(R.string.cd_unlike) else stringResource(R.string.cd_like)
    val moreLabel = stringResource(R.string.cd_more_options)
    val clickLabel = if (isYouTube) "open on YouTube" else "play"
    val onRowClick = onClick
    val rowActions = LocalTrackRowActions.current
    val onDownload = rowActions.onDownload?.takeIf { isYouTube && !song.remoteVideoId.isNullOrBlank() }
    val isDownloading = isYouTube && song.remoteVideoId != null && song.remoteVideoId in rowActions.downloadingVideoIds
    val downloadLabel = stringResource(R.string.cd_download)
    // One TalkBack stop per track: full spoken label, state, and Like / More as custom actions.
    val spokenLabel = buildString {
        rank?.let { append("$it. ") }
        append(song.title)
        append(", ")
        append(song.artistName)
        if (song.durationMs > 0L) append(", ${formatSpokenDuration(song.durationMs)}")
    }
    val spokenState = buildList {
        if (isCurrent) add(if (isPlaying) "now playing" else "paused")
        if (isLiked) add("liked")
        when {
            isDownloading -> add("opens on YouTube, downloading audio")
            isYouTube -> add("opens on YouTube")
            song.isOfflineAvailable -> add("available offline")
        }
    }.joinToString(", ")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SonoraShape.md)
            .background(
                if (isCurrent) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent
            )
            .testTag("track_row_${song.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
    Row(
        modifier = Modifier
            .weight(1f)
            .pressClickable(onClick = onClick, pressedScale = 0.98f)
            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp)
            .clearAndSetSemantics {
                contentDescription = spokenLabel
                if (spokenState.isNotEmpty()) stateDescription = spokenState
                role = Role.Button
                this.onClick(label = clickLabel) { onRowClick(); true }
                customActions = buildList {
                    if (onDownload != null && !isDownloading) {
                        add(CustomAccessibilityAction(downloadLabel) { onDownload(song); true })
                    }
                    add(CustomAccessibilityAction(likeLabel) { onLikeToggle(); true })
                    add(CustomAccessibilityAction(moreLabel) { onMoreClick(); true })
                }
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (rank != null) {
            Box(
                modifier = Modifier.width(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isCurrent && isPlaying) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Text(
                        text = "$rank",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
        }

        Box(modifier = Modifier.size(52.dp)) {
            ArtworkImage(
                artworkKey = song.artworkKey,
                contentDescription = null, // decorative: the row label names the track
                modifier = Modifier
                    .size(52.dp)
                    .clip(SonoraShape.sm),
            )
            if (isCurrent && rank == null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(SonoraShape.sm)
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                ),
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (song.isOfflineAvailable && !isYouTube) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
                Text(
                    text = song.artistName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isYouTube) {
                    // U3: say plainly that this row leaves the app instead of playing here.
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = stringResource(R.string.track_opens_in_youtube),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                    )
                } else {
                    Text(
                        text = "· ${formatDuration(song.durationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }

        if (trailingContent != null) {
            Box(modifier = Modifier.padding(end = 4.dp)) { trailingContent() }
        } else {
            // Reachable for TalkBack via the row's custom actions; hidden here to avoid duplicate stops.
            if (isDownloading) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else if (onDownload != null) {
                IconButton(
                    onClick = { onDownload(song) },
                    modifier = Modifier
                        .testTag("download_track_${song.id}")
                        .clearAndSetSemantics {},
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = downloadLabel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            if (onDownload == null) IconButton(
                onClick = onLikeToggle,
                modifier = Modifier
                    .testTag("like_track_${song.id}")
                    .clearAndSetSemantics {},
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isLiked) stringResource(R.string.cd_unlike) else stringResource(R.string.cd_like),
                    tint = if (isLiked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .testTag("more_track_${song.id}")
                    .clearAndSetSemantics {},
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.cd_more_options),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
