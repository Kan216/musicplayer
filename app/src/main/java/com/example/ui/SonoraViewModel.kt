package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AlbumEntity
import com.example.data.local.ArtistEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSummary
import com.example.data.local.SongEntity
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MusicRepository
import com.example.playback.PlaybackController
import com.example.playback.PlaybackUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SonoraViewModel(
    private val repository: MusicRepository,
    private val playbackController: PlaybackController,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    val songs: StateFlow<List<SongEntity>> = repository.allSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayed: StateFlow<List<SongEntity>> = repository.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistSummary>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val likedSongs: StateFlow<List<SongEntity>> = repository.likedSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val likedSongIds: StateFlow<Set<String>> = repository.likedSongIds
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val albums: StateFlow<List<AlbumEntity>> = repository.albums
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<ArtistEntity>> = repository.artists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val playbackState: StateFlow<PlaybackUiState> = playbackController.state

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        playbackController.connect()
        viewModelScope.launch {
            repository.ensureSeeded()
            val persistedQueue = repository.loadPersistedQueue()
            val all = repository.allSongs.first()
            val prefs = preferencesRepository.preferencesFlow.first()
            val initialQueue = persistedQueue.ifEmpty { all }
            val lastSong = prefs.lastSongId?.let { id -> initialQueue.firstOrNull { it.id == id } }
            playbackController.seedInitialState(initialQueue, lastSong, prefs.lastPositionMs)
        }
    }

    fun observePlaylist(playlistId: String): StateFlow<PlaylistEntity?> =
        repository.observePlaylist(playlistId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun observePlaylistSongs(playlistId: String): StateFlow<List<SongEntity>> =
        repository.observeSongsForPlaylist(playlistId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun playSong(song: SongEntity, queue: List<SongEntity>, shuffle: Boolean = false) {
        playbackController.playSong(song, queue, shuffle)
    }

    fun togglePlayPause() = playbackController.togglePlayPause()
    fun pausePlayback() = playbackController.pause()
    fun skipNext() = playbackController.skipNext()
    fun skipPrevious() = playbackController.skipPrevious()
    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)
    fun toggleShuffle() = playbackController.toggleShuffle()
    fun cycleRepeatMode() = playbackController.cycleRepeatMode()

    fun addToQueue(song: SongEntity) {
        playbackController.addToQueue(song)
        emitMessage("Added \"${song.title}\" to queue")
    }

    fun removeFromQueue(index: Int) {
        playbackController.removeFromQueue(index)
    }

    fun clearPlaybackError() = playbackController.clearError()

    fun toggleLike(songId: String) {
        viewModelScope.launch {
            val liked = repository.toggleLike(songId)
            emitMessage(if (liked) "Saved to Liked Songs" else "Removed from Liked Songs")
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun createPlaylist(name: String, description: String, initialSongId: String? = null) {
        viewModelScope.launch {
            val playlist = repository.createPlaylist(name, description)
            if (initialSongId != null) {
                repository.addSongToPlaylist(playlist.id, initialSongId)
            }
            emitMessage("Created playlist \"${playlist.name}\"")
        }
    }

    fun renamePlaylist(playlistId: String, name: String, description: String) {
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, name, description)
            emitMessage("Updated playlist")
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            emitMessage("Deleted playlist")
        }
    }

    fun addSongToPlaylist(playlistId: String, songId: String) {
        viewModelScope.launch {
            repository.addSongToPlaylist(playlistId, songId)
            emitMessage("Added to playlist")
        }
    }

    fun removeSongFromPlaylist(playlistId: String, songId: String) {
        viewModelScope.launch {
            repository.removeSongFromPlaylist(playlistId, songId)
        }
    }

    fun moveSongInPlaylist(playlistId: String, songId: String, delta: Int) {
        viewModelScope.launch {
            repository.moveSongInPlaylist(playlistId, songId, delta)
        }
    }

    fun importAudioUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val imported = repository.importLocalAudioUris(uris)
            emitMessage("Imported ${imported.size} local audio file${if (imported.size == 1) "" else "s"}")
        }
    }

    fun prepareAllOffline() {
        viewModelScope.launch {
            val count = repository.prepareAllSampleTracksForOffline()
            emitMessage(
                if (count > 0) "Cached $count bundled tracks for offline playback"
                else "All bundled tracks are already ready offline"
            )
        }
    }

    fun removeOfflineTrack(song: SongEntity) {
        viewModelScope.launch {
            repository.removeOfflineTrack(song)
            emitMessage("Removed offline copy of \"${song.title}\"")
        }
    }

    fun setGaplessPlayback(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setGaplessPlayback(enabled) }
    }

    fun setAutoResume(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoResumeOnHeadset(enabled) }
    }

    fun setAudioQuality(quality: String) {
        viewModelScope.launch { preferencesRepository.setAudioQuality(quality) }
    }

    fun setPreferYouTubeMusic(preferMusic: Boolean) {
        viewModelScope.launch { preferencesRepository.setPreferYouTubeMusic(preferMusic) }
    }

    fun recordYouTubeSearch(query: String) {
        viewModelScope.launch { preferencesRepository.addRecentYouTubeSearch(query) }
    }

    fun removeYouTubeSearch(query: String) {
        viewModelScope.launch { preferencesRepository.removeRecentYouTubeSearch(query) }
    }

    fun clearYouTubeSearches() {
        viewModelScope.launch { preferencesRepository.clearRecentYouTubeSearches() }
    }

    fun saveYouTubeLink(
        videoId: String,
        title: String,
        artist: String,
        playlistId: String?,
        saveToLiked: Boolean,
    ) {
        viewModelScope.launch {
            repository.saveYouTubeLink(videoId, title, artist, playlistId, saveToLiked)
            emitMessage(
                if (playlistId != null) "Saved \"$title\" to Library & playlist"
                else "Saved \"$title\" to Library"
            )
        }
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch { _events.emit(message) }
    }

    class Factory(
        private val repository: MusicRepository,
        private val playbackController: PlaybackController,
        private val preferencesRepository: UserPreferencesRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SonoraViewModel(repository, playbackController, preferencesRepository) as T
        }
    }
}
