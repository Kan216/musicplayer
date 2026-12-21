package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.AlbumEntity
import com.example.data.local.ArtistEntity
import com.example.data.local.AudioSourceType
import com.example.data.local.DownloadedTrackEntity
import com.example.data.local.LikedSongEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSongCrossRef
import com.example.data.local.PlaylistSummary
import com.example.data.local.RecentlyPlayedEntity
import com.example.data.local.SampleAudioGenerator
import com.example.data.local.SeedCatalog
import com.example.data.local.SongEntity
import com.example.data.local.SonoraDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class MusicRepository(
    private val context: Context,
    private val dao: SonoraDao,
    private val sampleAudioGenerator: SampleAudioGenerator,
) {
    val allSongs: Flow<List<SongEntity>> = dao.observeAllSongs()
    val offlineSongs: Flow<List<SongEntity>> = dao.observeOfflineSongs()
    val localImportedSongs: Flow<List<SongEntity>> = dao.observeSongsBySource(AudioSourceType.LOCAL_IMPORT)
    val artists: Flow<List<ArtistEntity>> = dao.observeArtists()
    val albums: Flow<List<AlbumEntity>> = dao.observeAlbums()
    val playlists: Flow<List<PlaylistSummary>> = dao.observePlaylistSummaries()
    val likedSongIds: Flow<List<String>> = dao.observeLikedSongIds()
    val likedSongs: Flow<List<SongEntity>> = dao.observeLikedSongs()
    val downloadedTracks: Flow<List<DownloadedTrackEntity>> = dao.observeDownloadedTracks()
    val recentlyPlayed: Flow<List<SongEntity>> = dao.observeRecentlyPlayedSongs()
    val recentlyPlayedEntries: Flow<List<RecentlyPlayedEntity>> = dao.observeRecentlyPlayedEntries()

    fun observePlaylist(playlistId: String): Flow<PlaylistEntity?> = dao.observePlaylistById(playlistId)
    fun observeSongsForPlaylist(playlistId: String): Flow<List<SongEntity>> = dao.observeSongsForPlaylist(playlistId)

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.countSongs() == 0) {
            val now = System.currentTimeMillis()
            dao.upsertArtists(SeedCatalog.artists())
            dao.upsertAlbums(SeedCatalog.albums())
            val songs = SeedCatalog.songs(now)
            dao.upsertSongs(songs)
            dao.upsertPlaylists(SeedCatalog.playlists(now))
            dao.insertPlaylistSongs(SeedCatalog.playlistCrossRefs(now))
            dao.insertLikedSongs(SeedCatalog.likes(now))
            dao.insertRecentlyPlayedAll(SeedCatalog.recentlyPlayed(now))
            dao.replacePlaybackQueue(songs.map { it.id })
        }
    }

    /**
     * Ensures a playable local URI exists for bundled sample tracks before handing them to ExoPlayer.
     */
    suspend fun resolvePlayableUri(song: SongEntity): String? = withContext(Dispatchers.IO) {
        if (song.sourceType == AudioSourceType.LOCAL_IMPORT) {
            return@withContext song.localUri
        }
        if (song.sourceType == AudioSourceType.YOUTUBE_DISCOVERY) {
            return@withContext null
        }
        val existing = song.localUri
        if (!existing.isNullOrBlank()) {
            return@withContext existing
        }
        val (uriString, fileSize) = sampleAudioGenerator.ensureSampleFile(song.id, song.synthSeed)
        dao.updateSongLocalFile(song.id, uriString, fileSize, offline = true)
        dao.upsertDownloadedTrack(
            DownloadedTrackEntity(
                songId = song.id,
                localUri = uriString,
                fileSizeBytes = fileSize,
                format = "WAV",
            )
        )
        uriString
    }

    suspend fun prepareAllSampleTracksForOffline(): Int = withContext(Dispatchers.IO) {
        var prepared = 0
        val current = SeedCatalog.songs(System.currentTimeMillis())
        for (template in current) {
            val dbSong = dao.getSongById(template.id) ?: continue
            if (dbSong.localUri.isNullOrBlank()) {
                resolvePlayableUri(dbSong)
                prepared++
            }
        }
        prepared
    }

    suspend fun importLocalAudioUris(uris: List<Uri>): List<SongEntity> = withContext(Dispatchers.IO) {
        val imported = mutableListOf<SongEntity>()
        val contentResolver = context.contentResolver
        for (uri in uris) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // Provider may only grant temporary access
            }

            var displayName = "Imported Track"
            var fileSize = 0L
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) fileSize = cursor.getLong(sizeIdx)
                    }
                }

            val retriever = MediaMetadataRetriever()
            var title = displayName.substringBeforeLast(".")
            var artist = "Local Artist"
            var album = "Local Music"
            var durationMs = 0L
            try {
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }?.let { title = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() }?.let { artist = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                    ?.takeIf { it.isNotBlank() }?.let { album = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.let { durationMs = it }
            } catch (_: Exception) {
                // Keep fallback metadata
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }

            val ext = displayName.substringAfterLast(".", "AUDIO").uppercase()
            val quality = when (ext) {
                "FLAC" -> "FLAC · Lossless"
                "WAV" -> "WAV · Uncompressed"
                "M4A", "AAC" -> "M4A · High Quality"
                "MP3" -> "MP3 · Local"
                else -> "$ext · Local"
            }
            val songId = "local_${UUID.randomUUID()}"
            val entity = SongEntity(
                id = songId,
                title = title,
                artistId = "artist_local_${artist.lowercase().replace(" ", "_")}",
                artistName = artist,
                albumId = "album_local_${album.lowercase().replace(" ", "_")}",
                albumTitle = album,
                durationMs = if (durationMs > 0L) durationMs else 180_000L,
                artworkKey = "img_album_velvet",
                sourceType = AudioSourceType.LOCAL_IMPORT,
                localUri = uri.toString(),
                genre = "Local Music",
                releaseYear = 2026,
                audioQualityLabel = quality,
                fileSizeBytes = fileSize,
                isOfflineAvailable = true,
                lyrics = "",
                addedAt = System.currentTimeMillis(),
            )
            dao.upsertSong(entity)
            dao.upsertDownloadedTrack(
                DownloadedTrackEntity(
                    songId = songId,
                    localUri = uri.toString(),
                    fileSizeBytes = fileSize,
                    format = ext,
                )
            )
            imported.add(entity)
        }
        imported
    }

    suspend fun removeOfflineTrack(song: SongEntity) = withContext(Dispatchers.IO) {
        dao.deleteDownloadedTrack(song.id)
        if (song.sourceType == AudioSourceType.LOCAL_IMPORT) {
            dao.deleteSongById(song.id)
        } else {
            song.localUri?.let { uriStr ->
                val path = Uri.parse(uriStr).path
                if (path != null) {
                    val file = java.io.File(path)
                    if (file.exists()) file.delete()
                }
            }
            dao.updateSongLocalFile(song.id, localUri = null, fileSizeBytes = 0L, offline = false)
        }
    }

    suspend fun saveYouTubeLink(
        videoId: String,
        title: String,
        artistName: String,
        playlistId: String? = null,
        saveToLiked: Boolean = true,
    ): SongEntity = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim().ifBlank { "YouTube Track" }
        val cleanArtist = artistName.trim().ifBlank { "YouTube Artist" }
        val songId = "yt_$videoId"
        val thumbUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        val entity = SongEntity(
            id = songId,
            title = cleanTitle,
            artistId = "yt_artist_${cleanArtist.lowercase().replace(" ", "_")}",
            artistName = cleanArtist,
            albumId = "yt_saved_links",
            albumTitle = "Saved from YouTube",
            durationMs = 0L,
            artworkKey = thumbUrl,
            sourceType = AudioSourceType.YOUTUBE_DISCOVERY,
            localUri = null,
            remoteVideoId = videoId,
            genre = "YouTube",
            releaseYear = 2026,
            audioQualityLabel = "YouTube · Link",
            fileSizeBytes = 0L,
            isOfflineAvailable = false,
            addedAt = System.currentTimeMillis(),
        )
        dao.upsertSong(entity)
        if (saveToLiked) {
            dao.insertLikedSong(LikedSongEntity(songId))
        }
        if (playlistId != null) {
            val nextPos = dao.getNextPlaylistPosition(playlistId)
            dao.insertPlaylistSong(PlaylistSongCrossRef(playlistId, songId, nextPos, System.currentTimeMillis()))
            dao.touchPlaylist(playlistId, System.currentTimeMillis())
        }
        entity
    }

    suspend fun toggleLike(songId: String): Boolean = withContext(Dispatchers.IO) {
        val liked = dao.isSongLiked(songId)
        if (liked) {
            dao.deleteLikedSong(songId)
            false
        } else {
            dao.insertLikedSong(LikedSongEntity(songId))
            true
        }
    }

    suspend fun recordPlayed(songId: String, positionMs: Long = 0L) = withContext(Dispatchers.IO) {
        dao.upsertRecentlyPlayed(
            RecentlyPlayedEntity(
                songId = songId,
                playedAt = System.currentTimeMillis(),
                lastPositionMs = positionMs,
            )
        )
        dao.incrementPlayCount(songId)
    }

    suspend fun createPlaylist(name: String, description: String): PlaylistEntity = withContext(Dispatchers.IO) {
        val artworkKeys = listOf("img_album_midnight", "img_album_velvet", "img_album_horizon", "img_album_pulse")
        val now = System.currentTimeMillis()
        val entity = PlaylistEntity(
            id = "pl_${UUID.randomUUID()}",
            name = name.trim().ifBlank { "New Playlist" },
            description = description.trim().ifBlank { "Custom playlist in Sonora" },
            artworkKey = artworkKeys[(now % artworkKeys.size).toInt().coerceIn(0, artworkKeys.lastIndex)],
            createdAt = now,
            updatedAt = now,
        )
        dao.upsertPlaylist(entity)
        entity
    }

    suspend fun renamePlaylist(playlistId: String, name: String, description: String) = withContext(Dispatchers.IO) {
        dao.updatePlaylist(playlistId, name.trim(), description.trim(), System.currentTimeMillis())
    }

    suspend fun deletePlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        dao.deletePlaylist(playlistId)
    }

    suspend fun addSongToPlaylist(playlistId: String, songId: String) = withContext(Dispatchers.IO) {
        val nextPos = dao.getNextPlaylistPosition(playlistId)
        dao.insertPlaylistSong(PlaylistSongCrossRef(playlistId, songId, nextPos, System.currentTimeMillis()))
        dao.touchPlaylist(playlistId, System.currentTimeMillis())
    }

    suspend fun removeSongFromPlaylist(playlistId: String, songId: String) = withContext(Dispatchers.IO) {
        dao.removeSongFromPlaylist(playlistId, songId)
        val remaining = dao.getPlaylistSongIds(playlistId)
        dao.reorderPlaylistSongs(playlistId, remaining)
    }

    suspend fun moveSongInPlaylist(playlistId: String, songId: String, delta: Int) = withContext(Dispatchers.IO) {
        val ids = dao.getPlaylistSongIds(playlistId).toMutableList()
        val fromIdx = ids.indexOf(songId)
        if (fromIdx < 0) return@withContext
        val toIdx = (fromIdx + delta).coerceIn(0, ids.lastIndex)
        if (fromIdx == toIdx) return@withContext
        val item = ids.removeAt(fromIdx)
        ids.add(toIdx, item)
        dao.reorderPlaylistSongs(playlistId, ids)
    }

    suspend fun savePlaybackQueue(songIds: List<String>) = withContext(Dispatchers.IO) {
        dao.replacePlaybackQueue(songIds)
    }

    suspend fun loadPersistedQueue(): List<SongEntity> = withContext(Dispatchers.IO) {
        dao.getPersistedQueueSongs()
    }
}
