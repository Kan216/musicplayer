package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.ui.components.SonoraMotion
import com.example.ui.theme.SonoraShape
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedContent
import androidx.compose.material3.HorizontalDivider
import com.example.ui.components.TrackRowActions
import com.example.ui.components.LocalTrackRowActions
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.download.MediaLinks
import com.example.data.local.AudioSourceType
import com.example.data.local.SongEntity
import com.example.ui.components.CreateEditPlaylistDialog
import com.example.ui.components.MiniPlayer
import com.example.ui.components.SettingsSheet
import com.example.ui.components.TrackOptionsSheet
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.YouTubeBrowserScreen

enum class SonoraTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    HOME(R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    EXPLORE(R.string.nav_explore, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
    LIBRARY(R.string.nav_library, Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
    DOWNLOADS(R.string.nav_downloads, Icons.Filled.Download, Icons.Outlined.Download, "nav_downloads"),
}

@Composable
fun SonoraApp(viewModel: SonoraViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val likedSongs by viewModel.likedSongs.collectAsStateWithLifecycle()
    val likedSongIds by viewModel.likedSongIds.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val ytDlpEngine by viewModel.ytDlpEngine.collectAsStateWithLifecycle()
    val pendingTab by viewModel.pendingTab.collectAsStateWithLifecycle()
    val showIntro by viewModel.showIntro.collectAsStateWithLifecycle()
    val activeDownloadCount = downloads.count { it.status.isActive }
    val downloadingVideoIds = remember(downloads) {
        downloads.filter { it.status.isActive }
            .mapNotNull { MediaLinks.extractYouTubeVideoId(it.url) }
            .toSet()
    }

    var currentTab by rememberSaveable { mutableStateOf(SonoraTab.HOME) }
    var openPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    var openAlbumId by rememberSaveable { mutableStateOf<String?>(null) }
    var openArtistId by rememberSaveable { mutableStateOf<String?>(null) }
    var isNowPlayingOpen by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showCreatePlaylist by rememberSaveable { mutableStateOf(false) }
    var pendingSongForNewPlaylist by remember { mutableStateOf<String?>(null) }
    var optionsSong by remember { mutableStateOf<SongEntity?>(null) }
    var renamingPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    var youtubeBrowserQuery by rememberSaveable { mutableStateOf<String?>(null) }
    var youtubeBrowserVideoId by rememberSaveable { mutableStateOf<String?>(null) }
    var isYouTubeBrowserOpen by rememberSaveable { mutableStateOf(false) }

    // One scroll position per top-level tab, kept across tab switches and configuration changes.
    val tabListStates = SonoraTab.entries.associateWith {
        rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    }
    val coroutineScope = rememberCoroutineScope()

    // Zero-permission Storage Access Framework picker for MP3, FLAC, WAV, M4A, etc.
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importAudioUris(uris)
    }

    // Optional notification permission for Android 13+ background media controls
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun openYouTubeVideo(videoId: String) {
        viewModel.pausePlayback()
        youtubeBrowserVideoId = videoId
        youtubeBrowserQuery = ""
        isYouTubeBrowserOpen = true
    }

    fun openYouTubeSearch(query: String) {
        val clean = query.trim()
        if (clean.isNotEmpty()) viewModel.recordYouTubeSearch(clean)
        viewModel.pausePlayback()
        youtubeBrowserVideoId = null
        youtubeBrowserQuery = clean
        isYouTubeBrowserOpen = true
    }

    fun handlePlayOrOpenSong(song: SongEntity, queue: List<SongEntity>, shuffle: Boolean = false) {
        if (song.sourceType == AudioSourceType.YOUTUBE_DISCOVERY && !song.remoteVideoId.isNullOrBlank()) {
            openYouTubeVideo(song.remoteVideoId)
        } else {
            ensureNotificationPermission()
            viewModel.playSong(song, queue, shuffle = shuffle)
        }
    }

    fun clearDetailScreens() {
        openPlaylistId = null
        openAlbumId = null
        openArtistId = null
    }

    /** Re-selecting the visible tab scrolls it back to the top, as in most Android apps. */
    fun selectTab(tab: SonoraTab) {
        val onTabRoot = openPlaylistId == null && openAlbumId == null && openArtistId == null
        if (tab == currentTab && onTabRoot) {
            coroutineScope.launch { tabListStates.getValue(tab).animateScrollToItem(0) }
        } else {
            clearDetailScreens()
            currentTab = tab
        }
    }

    fun startDownload(input: String, title: String? = null, artist: String? = null, playlistId: String? = null): Boolean {
        // Progress notifications need this on Android 13+.
        ensureNotificationPermission()
        return viewModel.downloadAudio(input, title, artist, playlistId)
    }

    // Share-sheet links and download notifications route here.
    LaunchedEffect(pendingTab) {
        val tab = pendingTab ?: return@LaunchedEffect
        clearDetailScreens()
        isNowPlayingOpen = false
        isYouTubeBrowserOpen = false
        currentTab = tab
        if (tab == SonoraTab.DOWNLOADS) ensureNotificationPermission()
        viewModel.consumePendingTab()
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            val result = snackbarHostState.showSnackbar(
                message = msg.text,
                actionLabel = msg.actionLabel,
                withDismissAction = msg.isError,
                duration = if (msg.isError || msg.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) msg.onAction?.invoke()
        }
    }

    LaunchedEffect(playbackState.errorMessage) {
        val err = playbackState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = err,
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
        viewModel.clearPlaybackError()
    }

    // Android convention: Back from a top-level tab returns to the start tab before leaving the app.
    // Registered before the screens so detail screens and overlays (which add their own
    // BackHandlers later in composition) still take precedence.
    BackHandler(
        enabled = currentTab != SonoraTab.HOME &&
            openPlaylistId == null && openAlbumId == null && openArtistId == null,
    ) {
        currentTab = SonoraTab.HOME
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val useRail = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    SonoraTab.entries.forEach { tab ->
                        val selected = currentTab == tab && openPlaylistId == null && openAlbumId == null && openArtistId == null
                        NavigationRailItem(
                            selected = selected,
                            onClick = { selectTab(tab) },
                            icon = {
                                TabIcon(tab = tab, selected = selected, activeDownloads = activeDownloadCount)
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag(tab.tag),
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = SonoraShape.md,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            actionColor = MaterialTheme.colorScheme.primary,
                            dismissActionContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                bottomBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Transparent),
                    ) {
                        if (playbackState.currentSong != null) {
                            MiniPlayer(
                                playbackState = playbackState,
                                isLiked = playbackState.currentSong?.id in likedSongIds,
                                onExpand = { isNowPlayingOpen = true },
                                onPlayPause = {
                                    ensureNotificationPermission()
                                    viewModel.togglePlayPause()
                                },
                                onNext = viewModel::skipNext,
                                onLikeToggle = {
                                    playbackState.currentSong?.id?.let(viewModel::toggleLike)
                                },
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .align(Alignment.CenterHorizontally)
                                    .then(
                                        if (useRail) Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                        else Modifier
                                    ),
                            )
                        }
                        if (!useRail) {
                            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.08f))
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                tonalElevation = 0.dp,
                            ) {
                                SonoraTab.entries.forEach { tab ->
                                    val selected = currentTab == tab && openPlaylistId == null && openAlbumId == null && openArtistId == null
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { selectTab(tab) },
                                        icon = {
                                            TabIcon(tab = tab, selected = selected, activeDownloads = activeDownloadCount)
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        colors = NavigationBarItemDefaults.colors(
                                            // Colour alone marks the selected tab: no pill, calmer bar.
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = Color.Transparent,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                        modifier = Modifier.testTag(tab.tag),
                                    )
                                }
                            }
                        }
                    }
                },
            ) { innerPadding ->
                val contentModifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp)
                val safePadding = PaddingValues(
                    top = innerPadding.calculateTopPadding(),
                    bottom = innerPadding.calculateBottomPadding(),
                )

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val activePlaylistId = openPlaylistId
                    val activeAlbumId = openAlbumId
                    val activeArtistId = openArtistId
                    CompositionLocalProvider(
                        LocalTrackRowActions provides TrackRowActions(
                            onDownload = { song ->
                                ensureNotificationPermission()
                                viewModel.downloadSong(song)
                            },
                            downloadingVideoIds = downloadingVideoIds,
                        ),
                    ) {
                        when {
                            activeAlbumId != null -> {
                                val album = albums.firstOrNull { it.id == activeAlbumId }
                                if (album != null) {
                                    val albumSongs = songs.filter { it.albumId == album.id }
                                    AlbumDetailScreen(
                                        album = album,
                                        songs = albumSongs,
                                        likedSongIds = likedSongIds,
                                        playbackState = playbackState,
                                        onBack = { openAlbumId = null },
                                        onArtistClick = { artistId ->
                                            openAlbumId = null
                                            openArtistId = artistId
                                        },
                                        onPlayAll = { shuffle ->
                                            albumSongs.firstOrNull()?.let { first ->
                                                handlePlayOrOpenSong(first, albumSongs, shuffle = shuffle)
                                            }
                                        },
                                        onPlaySong = { song -> handlePlayOrOpenSong(song, albumSongs) },
                                        onLikeToggle = viewModel::toggleLike,
                                        onTrackMoreClick = { optionsSong = it },
                                        contentPadding = safePadding,
                                    )
                                } else {
                                    openAlbumId = null
                                }
                            }

                            activeArtistId != null -> {
                                val artist = artists.firstOrNull { it.id == activeArtistId }
                                if (artist != null) {
                                    val artistSongs = songs.filter { it.artistId == artist.id }
                                    val artistAlbums = albums.filter { it.artistId == artist.id }
                                    ArtistDetailScreen(
                                        artist = artist,
                                        albums = artistAlbums,
                                        songs = artistSongs,
                                        likedSongIds = likedSongIds,
                                        playbackState = playbackState,
                                        onBack = { openArtistId = null },
                                        onAlbumClick = { albumId -> openAlbumId = albumId },
                                        onPlayAll = { shuffle ->
                                            artistSongs.firstOrNull()?.let { first ->
                                                handlePlayOrOpenSong(first, artistSongs, shuffle = shuffle)
                                            }
                                        },
                                        onPlaySong = { song -> handlePlayOrOpenSong(song, artistSongs) },
                                        onLikeToggle = viewModel::toggleLike,
                                        onTrackMoreClick = { optionsSong = it },
                                        contentPadding = safePadding,
                                    )
                                } else {
                                    openArtistId = null
                                }
                            }

                            activePlaylistId != null -> {
                                val playlist by viewModel.observePlaylist(activePlaylistId).collectAsStateWithLifecycle()
                                val playlistSongs by viewModel.observePlaylistSongs(activePlaylistId).collectAsStateWithLifecycle()
                                val loadedPlaylist = playlist
                                if (loadedPlaylist != null) {
                                    PlaylistDetailScreen(
                                        playlist = loadedPlaylist,
                                        songs = playlistSongs,
                                        likedSongIds = likedSongIds,
                                        playbackState = playbackState,
                                        onBack = { openPlaylistId = null },
                                        onPlayAll = { shuffle ->
                                            playlistSongs.firstOrNull()?.let { first ->
                                                handlePlayOrOpenSong(first, playlistSongs, shuffle = shuffle)
                                            }
                                        },
                                        onPlaySong = { song -> handlePlayOrOpenSong(song, playlistSongs) },
                                        onRenameClick = { renamingPlaylistId = loadedPlaylist.id },
                                        onDeletePlaylist = {
                                            viewModel.deletePlaylist(loadedPlaylist.id)
                                            openPlaylistId = null
                                        },
                                        onMoveSong = { songId, delta ->
                                            viewModel.moveSongInPlaylist(loadedPlaylist.id, songId, delta)
                                        },
                                        onRemoveSong = { songId ->
                                            viewModel.removeSongFromPlaylist(loadedPlaylist.id, songId)
                                        },
                                        onLikeToggle = viewModel::toggleLike,
                                        onTrackMoreClick = { optionsSong = it },
                                        contentPadding = safePadding,
                                    )
                                }
                            }

                            else -> {
                                // Tabs crossfade with a slight rise so switching feels immediate but not abrupt.
                                AnimatedContent(
                                    targetState = currentTab,
                                    transitionSpec = {
                                        (fadeIn(SonoraMotion.quick(200, delayMs = 40)) +
                                            slideInVertically(SonoraMotion.quick(240, delayMs = 40)) { it / 40 }) togetherWith
                                            fadeOut(SonoraMotion.quick(100))
                                    },
                                    label = "tab_content",
                                ) { tab ->
                                    when (tab) {
                                        SonoraTab.HOME -> HomeScreen(
                                            songs = songs,
                                            recentlyPlayed = recentlyPlayed,
                                            playlists = playlists,
                                            likedSongIds = likedSongIds,
                                            playbackState = playbackState,
                                            onPlaySong = { song, queue -> handlePlayOrOpenSong(song, queue) },
                                            onTogglePlayPause = {
                                                ensureNotificationPermission()
                                                viewModel.togglePlayPause()
                                            },
                                            onOpenPlaylist = { openPlaylistId = it },
                                            onOpenLikedSongs = { currentTab = SonoraTab.LIBRARY },
                                            onOpenExplore = { currentTab = SonoraTab.EXPLORE },
                                            onLikeToggle = viewModel::toggleLike,
                                            onTrackMoreClick = { optionsSong = it },
                                            onOpenSettings = { showSettings = true },
                                            contentPadding = safePadding,
                                            modifier = contentModifier,
                                            listState = tabListStates.getValue(SonoraTab.HOME),
                                        showIntro = showIntro,
                                        onDismissIntro = viewModel::dismissIntro,
                                        )

                                        SonoraTab.EXPLORE -> ExploreScreen(
                                            query = searchQuery,
                                            recentYouTubeSearches = preferences.recentYouTubeSearches,
                                            onQueryChange = viewModel::updateSearchQuery,
                                            onSearchOnYouTube = ::openYouTubeSearch,
                                            onRemoveRecentSearch = viewModel::removeYouTubeSearch,
                                            onClearRecentSearches = viewModel::clearYouTubeSearches,
                                            songs = songs,
                                            artists = artists,
                                            likedSongIds = likedSongIds,
                                            playbackState = playbackState,
                                            onPlaySong = { song, queue -> handlePlayOrOpenSong(song, queue) },
                                            onArtistClick = { openArtistId = it },
                                            onLikeToggle = viewModel::toggleLike,
                                            onTrackMoreClick = { optionsSong = it },
                                            contentPadding = safePadding,
                                            modifier = contentModifier,
                                            listState = tabListStates.getValue(SonoraTab.EXPLORE),
                                        )

                                        SonoraTab.LIBRARY -> LibraryScreen(
                                            songs = songs,
                                            likedSongs = likedSongs,
                                            likedSongIds = likedSongIds,
                                            playlists = playlists,
                                            albums = albums,
                                            artists = artists,
                                            playbackState = playbackState,
                                            onPlaySong = { song, queue -> handlePlayOrOpenSong(song, queue) },
                                            onOpenPlaylist = { openPlaylistId = it },
                                            onOpenAlbum = { openAlbumId = it },
                                            onOpenArtist = { openArtistId = it },
                                            onCreatePlaylistClick = {
                                                pendingSongForNewPlaylist = null
                                                showCreatePlaylist = true
                                            },
                                            onImportAudioClick = {
                                                audioPickerLauncher.launch(arrayOf("audio/*"))
                                            },
                                            onLikeToggle = viewModel::toggleLike,
                                            onTrackMoreClick = { optionsSong = it },
                                            contentPadding = safePadding,
                                            modifier = contentModifier,
                                            listState = tabListStates.getValue(SonoraTab.LIBRARY),
                                        onOpenSettings = { showSettings = true },
                                        )

                                        SonoraTab.DOWNLOADS -> DownloadsScreen(
                                            songs = songs,
                                            likedSongIds = likedSongIds,
                                            playbackState = playbackState,
                                            downloads = downloads,
                                            engineStatus = ytDlpEngine,
                                            onDownloadLink = { link -> startDownload(link) },
                                            onCancelDownload = viewModel::cancelDownload,
                                            onRetryDownload = viewModel::retryDownload,
                                            onDismissDownload = viewModel::dismissDownload,
                                            onClearFinishedDownloads = viewModel::clearFinishedDownloads,
                                            onPlayDownloaded = { songId ->
                                                ensureNotificationPermission()
                                                viewModel.playDownloadedSong(songId)
                                            },
                                            onUpdateYtDlp = viewModel::updateYtDlp,
                                            onBrowseYouTube = { openYouTubeSearch("") },
                                            onPlaySong = { song, queue -> handlePlayOrOpenSong(song, queue) },
                                            onImportAudioClick = {
                                                audioPickerLauncher.launch(arrayOf("audio/*"))
                                            },
                                            onPrepareAllOfflineClick = viewModel::prepareAllOffline,
                                            onRemoveOfflineTrack = viewModel::removeOfflineTrack,
                                            onLikeToggle = viewModel::toggleLike,
                                            onTrackMoreClick = { optionsSong = it },
                                            contentPadding = safePadding,
                                            modifier = contentModifier,
                                            listState = tabListStates.getValue(SonoraTab.DOWNLOADS),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full-Screen Now Playing Overlay
        AnimatedVisibility(
            visible = isNowPlayingOpen && playbackState.currentSong != null,
            // Rises with a soft spring, leaves quickly: opening feels physical, closing gets out of the way.
            enter = slideInVertically(SonoraMotion.settle()) { it } + fadeIn(SonoraMotion.quick(160)),
            exit = slideOutVertically(SonoraMotion.quick(220)) { it } + fadeOut(SonoraMotion.quick(180, delayMs = 60)),
        ) {
            NowPlayingScreen(
                playbackState = playbackState,
                isLiked = playbackState.currentSong?.id in likedSongIds,
                onDismiss = { isNowPlayingOpen = false },
                onPlayPause = {
                    ensureNotificationPermission()
                    viewModel.togglePlayPause()
                },
                onNext = viewModel::skipNext,
                onPrevious = viewModel::skipPrevious,
                onSeek = viewModel::seekTo,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onLikeToggle = { playbackState.currentSong?.id?.let(viewModel::toggleLike) },
                onAddToPlaylistClick = { optionsSong = it },
                onJumpToQueueSong = { song ->
                    ensureNotificationPermission()
                    viewModel.playSong(song, playbackState.queue)
                },
                onRemoveFromQueue = viewModel::removeFromQueue,
                onOpenAlbum = { albumId ->
                    clearDetailScreens()
                    openAlbumId = albumId
                },
                onOpenArtist = { artistId ->
                    clearDetailScreens()
                    openArtistId = artistId
                },
            )
        }

        // In-App Chromium YouTube Browser Overlay
        AnimatedVisibility(
            visible = isYouTubeBrowserOpen,
            enter = slideInVertically(SonoraMotion.settle()) { it } + fadeIn(SonoraMotion.quick(160)),
            exit = slideOutVertically(SonoraMotion.quick(220)) { it } + fadeOut(SonoraMotion.quick(180, delayMs = 60)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                YouTubeBrowserScreen(
                    initialQuery = youtubeBrowserQuery.orEmpty(),
                    initialVideoId = youtubeBrowserVideoId,
                    preferMusicMode = preferences.preferYouTubeMusic,
                    playlists = playlists,
                    contentPadding = PaddingValues(0.dp),
                    onToggleMusicMode = viewModel::setPreferYouTubeMusic,
                    onRecordSearch = viewModel::recordYouTubeSearch,
                    onSaveTrack = { videoId, title, artist, playlistId, saveToLiked ->
                        viewModel.saveYouTubeLink(videoId, title, artist, playlistId, saveToLiked)
                    },
                    onClose = { isYouTubeBrowserOpen = false },
                    downloads = downloads,
                    onDownloadAudio = { videoId, title, artist, playlistId ->
                        startDownload(MediaLinks.canonicalYouTubeUrl(videoId), title, artist, playlistId)
                    },
                )
            }
        }
    }

    // Track 3-dot Options Sheet
    optionsSong?.let { song ->
        TrackOptionsSheet(
            song = song,
            isLiked = likedSongIds.contains(song.id),
            playlists = playlists,
            onDismiss = { optionsSong = null },
            onToggleLike = { viewModel.toggleLike(song.id) },
            onAddToQueue = { viewModel.addToQueue(song) },
            onAddToPlaylist = { playlistId -> viewModel.addSongToPlaylist(playlistId, song.id) },
            onCreatePlaylistAndAdd = {
                pendingSongForNewPlaylist = song.id
                showCreatePlaylist = true
            },
            onOpenYouTube = ::openYouTubeVideo,
            onRemoveOffline = { viewModel.removeOfflineTrack(song) },
            onDownloadAudio = if (song.sourceType == AudioSourceType.YOUTUBE_DISCOVERY && song.remoteVideoId != null) {
                {
                    ensureNotificationPermission()
                    viewModel.downloadSong(song)
                }
            } else {
                null
            },
        )
    }

    // Create Playlist Dialog
    if (showCreatePlaylist) {
        CreateEditPlaylistDialog(
            title = "Create Playlist",
            confirmLabel = "Create",
            onDismiss = {
                showCreatePlaylist = false
                pendingSongForNewPlaylist = null
            },
            onConfirm = { name, desc ->
                viewModel.createPlaylist(name, desc, pendingSongForNewPlaylist)
                showCreatePlaylist = false
                pendingSongForNewPlaylist = null
            },
        )
    }

    // Rename Playlist Dialog
    renamingPlaylistId?.let { plId ->
        val existing = playlists.firstOrNull { it.id == plId }
        CreateEditPlaylistDialog(
            title = "Edit Playlist",
            initialName = existing?.name.orEmpty(),
            initialDescription = existing?.description.orEmpty(),
            confirmLabel = "Save",
            onDismiss = { renamingPlaylistId = null },
            onConfirm = { name, desc ->
                viewModel.renamePlaylist(plId, name, desc)
                renamingPlaylistId = null
            },
        )
    }

    // Audio Settings Sheet (DataStore)
    if (showSettings) {
        SettingsSheet(
            preferences = preferences,
            onDismiss = { showSettings = false },
            onToggleGapless = viewModel::setGaplessPlayback,
            onToggleAutoResume = viewModel::setAutoResume,
            onSelectQuality = viewModel::setAudioQuality,
            onToggleHighContrast = viewModel::setHighContrast,
        )
    }
}

@Composable
private fun TabIcon(tab: SonoraTab, selected: Boolean, activeDownloads: Int) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == SonoraTab.DOWNLOADS && activeDownloads > 0) {
        val badgeDescription = stringResource(R.string.nav_downloads_badge, activeDownloads)
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) { Text("$activeDownloads") }
            },
        ) {
            Icon(imageVector = icon, contentDescription = "${stringResource(tab.labelRes)}, $badgeDescription")
        }
    } else {
        Icon(imageVector = icon, contentDescription = stringResource(tab.labelRes))
    }
}
