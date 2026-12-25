package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object AudioSourceType {
    const val SAMPLE = "SAMPLE"
    const val LOCAL_IMPORT = "LOCAL_IMPORT"
    const val YOUTUBE_DISCOVERY = "YOUTUBE_DISCOVERY"

    /** Audio pulled from YouTube with yt-dlp and stored on the device. */
    const val YOUTUBE_DOWNLOAD = "YOUTUBE_DOWNLOAD"

    /** True when [sourceType] has a playable file on the device that the user brought in. */
    fun isUserFile(sourceType: String): Boolean =
        sourceType == LOCAL_IMPORT || sourceType == YOUTUBE_DOWNLOAD

    fun isYouTube(sourceType: String): Boolean =
        sourceType == YOUTUBE_DISCOVERY || sourceType == YOUTUBE_DOWNLOAD
}

@Entity(tableName = "artists")
data class ArtistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val bio: String,
    val artworkKey: String,
    val monthlyListeners: String,
)

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val artworkKey: String,
    val releaseYear: Int,
    val genre: String,
)

@Entity(
    tableName = "songs",
    indices = [Index("artistId"), Index("albumId"), Index("sourceType")],
)
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val albumId: String,
    val albumTitle: String,
    val durationMs: Long,
    val artworkKey: String,
    val sourceType: String,
    val localUri: String? = null,
    val remoteVideoId: String? = null,
    val genre: String = "Ambient",
    val releaseYear: Int = 2026,
    val audioQualityLabel: String = "WAV · 44.1 kHz",
    val fileSizeBytes: Long = 0L,
    val isOfflineAvailable: Boolean = true,
    val synthSeed: Int = 0,
    val lyrics: String = "",
    val playCount: Int = 0,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val artworkKey: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("songId")],
)
data class PlaylistSongCrossRef(
    val playlistId: String,
    val songId: String,
    val position: Int,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "liked_songs")
data class LikedSongEntity(
    @PrimaryKey val songId: String,
    val likedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "downloaded_tracks")
data class DownloadedTrackEntity(
    @PrimaryKey val songId: String,
    val localUri: String,
    val fileSizeBytes: Long,
    val format: String,
    val downloadedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "recently_played")
data class RecentlyPlayedEntity(
    @PrimaryKey val songId: String,
    val playedAt: Long = System.currentTimeMillis(),
    val lastPositionMs: Long = 0L,
)

@Entity(tableName = "playback_queue")
data class PlaybackQueueEntity(
    @PrimaryKey val position: Int,
    val songId: String,
)

data class PlaylistSummary(
    val id: String,
    val name: String,
    val description: String,
    val artworkKey: String,
    val trackCount: Int,
    val createdAt: Long,
    val updatedAt: Long,
)
