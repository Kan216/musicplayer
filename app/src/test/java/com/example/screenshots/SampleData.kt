package com.example.screenshots

import com.example.data.download.DownloadStatus
import com.example.data.download.EngineState
import com.example.data.download.YtDlpDownload
import com.example.data.download.YtDlpEngineStatus
import com.example.data.local.AlbumEntity
import com.example.data.local.ArtistEntity
import com.example.data.local.AudioSourceType
import com.example.data.local.PlaylistSummary
import com.example.data.local.SongEntity
import com.example.playback.PlaybackUiState

/** Deterministic fake catalogue used by the screenshot and accessibility tests. */
object SampleData {
    private val arts = listOf("img_album_midnight", "img_album_velvet", "img_album_horizon", "img_album_pulse")
    private val titles = listOf(
        "Midnight Drive", "Velvet Hours", "Horizon Line", "Pulse Theory", "Neon Rain",
        "Glass Harbor", "Slow Orbit", "Paper Moons", "Afterglow", "Static Bloom",
    )
    private val artistNames = listOf("Kael Voss", "Mira Sol", "The Low Tides", "Juno Park")

    val artists = artistNames.mapIndexed { i, name ->
        ArtistEntity("a$i", name, "Producer and songwriter.", arts[i], "${(i + 2) * 113}K")
    }

    val albums = artists.mapIndexed { i, a ->
        AlbumEntity("al$i", titles[i], a.id, a.name, arts[i], 2024 + (i % 3), "Synthwave")
    }

    val songs: List<SongEntity> = titles.mapIndexed { i, t ->
        val a = artists[i % artists.size]
        val source = when (i) {
            3 -> AudioSourceType.YOUTUBE_DOWNLOAD
            5 -> AudioSourceType.YOUTUBE_DISCOVERY
            7 -> AudioSourceType.LOCAL_IMPORT
            else -> AudioSourceType.SAMPLE
        }
        SongEntity(
            id = "s$i",
            title = t,
            artistId = a.id,
            artistName = a.name,
            albumId = "al${i % albums.size}",
            albumTitle = albums[i % albums.size].title,
            durationMs = 150_000L + i * 13_000L,
            artworkKey = arts[i % arts.size],
            sourceType = source,
            remoteVideoId = if (source == AudioSourceType.YOUTUBE_DISCOVERY) "dQw4w9WgXcQ" else null,
            isOfflineAvailable = source != AudioSourceType.YOUTUBE_DISCOVERY,
            addedAt = 1_700_000_000_000L - i * 1000L,
            fileSizeBytes = 4_200_000L + i * 310_000L,
            lyrics = if (i == 0) "[00:05.00]City lights below\n[00:12.50]Engine hum and radio\n[00:20.00]We drive until the morning" else "",
        )
    }

    val playlists = listOf(
        PlaylistSummary("p1", "Late Night Focus", "Deep work", arts[2], 12, 0L, 2L),
        PlaylistSummary("p2", "Road Trip", "Windows down", arts[1], 24, 0L, 1L),
        PlaylistSummary("p3", "Rainy Sundays", "Slow and warm", arts[3], 8, 0L, 0L),
    )

    val playback = PlaybackUiState(
        currentSong = songs[0],
        queue = songs.take(6),
        currentIndex = 0,
        isPlaying = true,
        positionMs = 64_000L,
        durationMs = songs[0].durationMs,
    )

    val downloads = listOf(
        YtDlpDownload(
            id = "d1", url = "https://youtu.be/abc", isYouTube = true, title = "Live at the Lighthouse",
            artist = "Mira Sol", status = DownloadStatus.DOWNLOADING, progress = 0.42f, etaSeconds = 37,
        ),
        YtDlpDownload(
            id = "d2", url = "https://youtu.be/def", isYouTube = true, title = "Unavailable upload",
            status = DownloadStatus.FAILED, error = "This video is private.",
        ),
        YtDlpDownload(
            id = "d3", url = "https://youtu.be/ghi", isYouTube = true, title = "Refused upload",
            status = DownloadStatus.FAILED,
            error = "YouTube refused every download method (403). Tap Details to see why.",
            errorDetails = "yt-dlp 2026.12.12\n\ndefault:\nERROR: HTTP Error 403: Forbidden",
        ),
    )

    val engine = YtDlpEngineStatus(state = EngineState.READY, version = "2026.11.30")
}
