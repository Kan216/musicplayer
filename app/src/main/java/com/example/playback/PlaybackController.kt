package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.AudioSourceType
import com.example.data.local.SongEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.MusicRepository
import com.example.ui.components.resolveLocalArtworkRes
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class RepeatModeState(val playerMode: Int) {
    OFF(Player.REPEAT_MODE_OFF),
    ALL(Player.REPEAT_MODE_ALL),
    ONE(Player.REPEAT_MODE_ONE);

    fun next(): RepeatModeState = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

data class PlaybackUiState(
    val currentSong: SongEntity? = null,
    val queue: List<SongEntity> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val errorMessage: String? = null,
)

class PlaybackController(
    private val context: Context,
    private val repository: MusicRepository,
    private val preferences: UserPreferencesRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val songMap = mutableMapOf<String, SongEntity>()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startProgressLoop() else stopProgressLoop()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            val controller = mediaController
            _state.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = controller?.duration?.takeIf { d -> d > 0L } ?: it.durationMs,
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val controller = mediaController ?: return
            val id = mediaItem?.mediaId ?: return
            val song = songMap[id] ?: _state.value.queue.firstOrNull { it.id == id }
            val index = controller.currentMediaItemIndex
            _state.update {
                it.copy(
                    currentSong = song ?: it.currentSong,
                    currentIndex = index,
                    durationMs = controller.duration.takeIf { d -> d > 0L } ?: song?.durationMs ?: it.durationMs,
                    positionMs = controller.currentPosition.coerceAtLeast(0L),
                    errorMessage = null,
                )
            }
            if (song != null) {
                scope.launch {
                    repository.recordPlayed(song.id, 0L)
                    preferences.saveLastPlayback(song.id, 0L)
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Playback issue: ${error.localizedMessage ?: "Unsupported audio format"}",
                )
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, SonoraPlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    syncFromController(controller)
                } catch (_: Exception) {
                    // Service unavailable temporarily
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private fun syncFromController(controller: MediaController) {
        val currentId = controller.currentMediaItem?.mediaId
        val song = currentId?.let { songMap[it] } ?: _state.value.currentSong
        _state.update {
            it.copy(
                currentSong = song,
                isPlaying = controller.isPlaying,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = controller.duration.takeIf { d -> d > 0L } ?: song?.durationMs ?: it.durationMs,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = RepeatModeState.entries.firstOrNull { r -> r.playerMode == controller.repeatMode }
                    ?: RepeatModeState.OFF,
            )
        }
        if (controller.isPlaying) startProgressLoop()
    }

    fun playSong(song: SongEntity, queue: List<SongEntity>, shuffle: Boolean = false) {
        if (song.sourceType == AudioSourceType.YOUTUBE_DISCOVERY) {
            _state.update {
                it.copy(errorMessage = "Open YouTube tracks via the external link icon to comply with YouTube policies.")
            }
            return
        }
        scope.launch {
            val playableQueue = queue.filter { it.sourceType != AudioSourceType.YOUTUBE_DISCOVERY }
                .ifEmpty { listOf(song) }
            val finalQueue = if (shuffle) {
                val others = playableQueue.filterNot { it.id == song.id }.shuffled()
                listOf(song) + others
            } else {
                playableQueue
            }

            // Ensure target song's audio file exists immediately
            val targetUri = repository.resolvePlayableUri(song)
            if (targetUri == null) {
                _state.update { it.copy(errorMessage = "No playable audio file found for ${song.title}.") }
                return@launch
            }

            val updatedTarget = song.copy(localUri = targetUri, isOfflineAvailable = true)
            songMap[updatedTarget.id] = updatedTarget
            val resolvedQueue = finalQueue.map { item ->
                if (item.id == updatedTarget.id) {
                    updatedTarget
                } else {
                    val uri = repository.resolvePlayableUri(item)
                    item.copy(localUri = uri, isOfflineAvailable = uri != null).also { songMap[it.id] = it }
                }
            }

            val startIndex = resolvedQueue.indexOfFirst { it.id == updatedTarget.id }.coerceAtLeast(0)
            repository.savePlaybackQueue(resolvedQueue.map { it.id })
            repository.recordPlayed(updatedTarget.id, 0L)

            val mediaItems = resolvedQueue.mapNotNull { item ->
                val uriStr = item.localUri ?: return@mapNotNull null
                MediaItem.Builder()
                    .setMediaId(item.id)
                    .setUri(Uri.parse(uriStr))
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(item.title)
                            .setArtist(item.artistName)
                            .setAlbumTitle(item.albumTitle)
                            .setArtworkUri(artworkUriFor(item.artworkKey))
                            .build()
                    )
                    .build()
            }

            if (mediaItems.isEmpty()) return@launch

            _state.update {
                it.copy(
                    currentSong = updatedTarget,
                    queue = resolvedQueue,
                    currentIndex = startIndex,
                    durationMs = updatedTarget.durationMs,
                    positionMs = 0L,
                    shuffleEnabled = shuffle,
                    errorMessage = null,
                )
            }

            connect()
            val controller = mediaController
            if (controller != null) {
                controller.shuffleModeEnabled = shuffle
                controller.setMediaItems(mediaItems, startIndex, 0L)
                controller.prepare()
                controller.play()
            } else {
                // Retry once controller finishes binding
                delay(250)
                mediaController?.let { c ->
                    c.shuffleModeEnabled = shuffle
                    c.setMediaItems(mediaItems, startIndex, 0L)
                    c.prepare()
                    c.play()
                }
            }
        }
    }

    fun seedInitialState(queue: List<SongEntity>, initialSong: SongEntity?, positionMs: Long = 0L) {
        if (_state.value.currentSong != null) return
        val playable = queue.filter { it.sourceType != AudioSourceType.YOUTUBE_DISCOVERY }
        playable.forEach { songMap[it.id] = it }
        val chosen = initialSong ?: playable.firstOrNull() ?: return
        val idx = playable.indexOfFirst { it.id == chosen.id }.coerceAtLeast(0)
        _state.update {
            it.copy(
                currentSong = chosen,
                queue = playable,
                currentIndex = idx,
                durationMs = chosen.durationMs,
                positionMs = positionMs,
            )
        }
    }

    fun togglePlayPause() {
        val controller = mediaController
        val currentSong = _state.value.currentSong
        if (controller == null || controller.mediaItemCount == 0) {
            if (currentSong != null) {
                playSong(currentSong, _state.value.queue.ifEmpty { listOf(currentSong) })
            }
            return
        }
        if (controller.isPlaying) {
            controller.pause()
        } else {
            controller.play()
        }
    }

    fun pause() {
        mediaController?.pause()
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        mediaController?.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun skipNext() {
        val controller = mediaController
        if (controller != null && controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
            return
        }
        val queue = _state.value.queue
        if (queue.isEmpty()) return
        val nextIdx = (_state.value.currentIndex + 1) % queue.size
        playSong(queue[nextIdx], queue)
    }

    fun skipPrevious() {
        val controller = mediaController
        if (controller != null && controller.currentPosition > 3_000L) {
            controller.seekTo(0L)
            _state.update { it.copy(positionMs = 0L) }
            return
        }
        if (controller != null && controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
            return
        }
        val queue = _state.value.queue
        if (queue.isEmpty()) return
        val prevIdx = if (_state.value.currentIndex <= 0) queue.lastIndex else _state.value.currentIndex - 1
        playSong(queue[prevIdx], queue)
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        mediaController?.shuffleModeEnabled = next
        _state.update { it.copy(shuffleEnabled = next) }
        scope.launch { preferences.setShuffleEnabled(next) }
    }

    fun cycleRepeatMode() {
        val next = _state.value.repeatMode.next()
        mediaController?.repeatMode = next.playerMode
        _state.update { it.copy(repeatMode = next) }
        scope.launch { preferences.setRepeatMode(next.ordinal) }
    }

    fun addToQueue(song: SongEntity) {
        if (song.sourceType == AudioSourceType.YOUTUBE_DISCOVERY) return
        scope.launch {
            val uri = repository.resolvePlayableUri(song) ?: return@launch
            val resolved = song.copy(localUri = uri, isOfflineAvailable = true)
            songMap[resolved.id] = resolved
            val newQueue = _state.value.queue.toMutableList().apply { add(resolved) }
            _state.update { it.copy(queue = newQueue) }
            repository.savePlaybackQueue(newQueue.map { it.id })
            mediaController?.addMediaItem(
                MediaItem.Builder()
                    .setMediaId(resolved.id)
                    .setUri(Uri.parse(uri))
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(resolved.title)
                            .setArtist(resolved.artistName)
                            .setAlbumTitle(resolved.albumTitle)
                            .setArtworkUri(artworkUriFor(resolved.artworkKey))
                            .build()
                    )
                    .build()
            )
        }
    }

    fun removeFromQueue(index: Int) {
        val currentQueue = _state.value.queue
        if (index !in currentQueue.indices) return
        val updated = currentQueue.toMutableList().apply { removeAt(index) }
        _state.update { it.copy(queue = updated) }
        mediaController?.let { c ->
            if (index < c.mediaItemCount) c.removeMediaItem(index)
        }
        scope.launch { repository.savePlaybackQueue(updated.map { it.id }) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L } ?: _state.value.durationMs
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                }
                delay(300L)
            }
        }
    }

    private fun stopProgressLoop() {
        progressJob?.cancel()
        progressJob = null
    }

    fun release() {
        stopProgressLoop()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    /** Lock screen / notification artwork: remote thumbnails, downloaded covers or bundled art. */
    private fun artworkUriFor(artworkKey: String): Uri =
        if (artworkKey.startsWith("http") || artworkKey.startsWith("file:")) {
            Uri.parse(artworkKey)
        } else {
            Uri.parse("android.resource://${context.packageName}/${resolveLocalArtworkRes(artworkKey)}")
        }

}
