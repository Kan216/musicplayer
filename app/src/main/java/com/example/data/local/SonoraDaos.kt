package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SonoraDao {

    // Songs
    @Query("SELECT * FROM songs ORDER BY addedAt DESC")
    fun observeAllSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isOfflineAvailable = 1 ORDER BY addedAt DESC")
    fun observeOfflineSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE sourceType = :sourceType ORDER BY addedAt DESC")
    fun observeSongsBySource(sourceType: String): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE id = :songId LIMIT 1")
    suspend fun getSongById(songId: String): SongEntity?

    @Query("SELECT * FROM songs WHERE id IN (:songIds)")
    suspend fun getSongsByIds(songIds: List<String>): List<SongEntity>

    @Query("SELECT COUNT(*) FROM songs")
    suspend fun countSongs(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSongs(songs: List<SongEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSong(song: SongEntity)

    /**
     * Insert-or-update without the delete step of REPLACE, so playlist / like rows that
     * reference the song through CASCADE foreign keys survive.
     */
    @Upsert
    suspend fun upsertSongKeepingRelations(song: SongEntity)

    @Query("UPDATE songs SET localUri = :localUri, fileSizeBytes = :fileSizeBytes, isOfflineAvailable = :offline WHERE id = :songId")
    suspend fun updateSongLocalFile(songId: String, localUri: String?, fileSizeBytes: Long, offline: Boolean)

    @Query("UPDATE songs SET playCount = playCount + 1 WHERE id = :songId")
    suspend fun incrementPlayCount(songId: String)

    @Query("DELETE FROM songs WHERE id = :songId")
    suspend fun deleteSongById(songId: String)

    // Artists & Albums
    @Query("SELECT * FROM artists ORDER BY name ASC")
    fun observeArtists(): Flow<List<ArtistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArtists(artists: List<ArtistEntity>)

    @Query("SELECT * FROM albums ORDER BY releaseYear DESC, title ASC")
    fun observeAlbums(): Flow<List<AlbumEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlbums(albums: List<AlbumEntity>)

    // Playlists
    @Query(
        """
        SELECT p.id, p.name, p.description, p.artworkKey,
               COUNT(ps.songId) AS trackCount, p.createdAt, p.updatedAt
        FROM playlists p
        LEFT JOIN playlist_songs ps ON p.id = ps.playlistId
        GROUP BY p.id
        ORDER BY p.updatedAt DESC
        """
    )
    fun observePlaylistSummaries(): Flow<List<PlaylistSummary>>

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    fun observePlaylistById(playlistId: String): Flow<PlaylistEntity?>

    @Query(
        """
        SELECT s.* FROM songs s
        INNER JOIN playlist_songs ps ON s.id = ps.songId
        WHERE ps.playlistId = :playlistId
        ORDER BY ps.position ASC
        """
    )
    fun observeSongsForPlaylist(playlistId: String): Flow<List<SongEntity>>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun getNextPlaylistPosition(playlistId: String): Int

    @Query("SELECT songId FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getPlaylistSongIds(playlistId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylists(playlists: List<PlaylistEntity>)

    @Query("UPDATE playlists SET name = :name, description = :description, updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun updatePlaylist(playlistId: String, name: String, description: String, updatedAt: Long)

    @Query("UPDATE playlists SET updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun touchPlaylist(playlistId: String, updatedAt: Long)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistSong(ref: PlaylistSongCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistSongs(refs: List<PlaylistSongCrossRef>)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSongFromPlaylist(playlistId: String, songId: String)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun clearPlaylistSongs(playlistId: String)

    @Transaction
    suspend fun reorderPlaylistSongs(playlistId: String, orderedSongIds: List<String>) {
        clearPlaylistSongs(playlistId)
        val now = System.currentTimeMillis()
        val refs = orderedSongIds.mapIndexed { index, songId ->
            PlaylistSongCrossRef(
                playlistId = playlistId,
                songId = songId,
                position = index,
                addedAt = now,
            )
        }
        insertPlaylistSongs(refs)
        touchPlaylist(playlistId, now)
    }

    // Liked songs
    @Query("SELECT songId FROM liked_songs ORDER BY likedAt DESC")
    fun observeLikedSongIds(): Flow<List<String>>

    @Query(
        """
        SELECT s.* FROM songs s
        INNER JOIN liked_songs l ON s.id = l.songId
        ORDER BY l.likedAt DESC
        """
    )
    fun observeLikedSongs(): Flow<List<SongEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM liked_songs WHERE songId = :songId)")
    suspend fun isSongLiked(songId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLikedSong(entity: LikedSongEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLikedSongs(entities: List<LikedSongEntity>)

    @Query("DELETE FROM liked_songs WHERE songId = :songId")
    suspend fun deleteLikedSong(songId: String)

    // Downloaded / Offline tracks
    @Query("SELECT * FROM downloaded_tracks ORDER BY downloadedAt DESC")
    fun observeDownloadedTracks(): Flow<List<DownloadedTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownloadedTrack(entity: DownloadedTrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownloadedTracks(entities: List<DownloadedTrackEntity>)

    @Query("DELETE FROM downloaded_tracks WHERE songId = :songId")
    suspend fun deleteDownloadedTrack(songId: String)

    // Recently played
    @Query(
        """
        SELECT s.* FROM songs s
        INNER JOIN recently_played r ON s.id = r.songId
        ORDER BY r.playedAt DESC
        LIMIT 12
        """
    )
    fun observeRecentlyPlayedSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM recently_played ORDER BY playedAt DESC LIMIT 12")
    fun observeRecentlyPlayedEntries(): Flow<List<RecentlyPlayedEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentlyPlayed(entity: RecentlyPlayedEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRecentlyPlayedAll(entities: List<RecentlyPlayedEntity>)

    // Persisted queue
    @Query(
        """
        SELECT s.* FROM songs s
        INNER JOIN playback_queue q ON s.id = q.songId
        ORDER BY q.position ASC
        """
    )
    suspend fun getPersistedQueueSongs(): List<SongEntity>

    @Query("DELETE FROM playback_queue")
    suspend fun clearPlaybackQueue()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaybackQueue(items: List<PlaybackQueueEntity>)

    @Transaction
    suspend fun replacePlaybackQueue(songIds: List<String>) {
        clearPlaybackQueue()
        insertPlaybackQueue(songIds.mapIndexed { idx, id -> PlaybackQueueEntity(position = idx, songId = id) })
    }
}
