package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.download.DownloadStatus
import com.example.data.download.YtDlpDownload
import com.example.data.local.PlaylistSummary

private val ALLOWED_YOUTUBE_HOSTS = setOf(
    "m.youtube.com",
    "www.youtube.com",
    "youtube.com",
    "music.youtube.com",
    "youtu.be",
    "youtube-nocookie.com",
    "accounts.google.com",
    "consent.youtube.com",
    "consent.google.com",
)

private fun isAllowedInAppUrl(uri: Uri): Boolean {
    if (uri.scheme?.lowercase() != "https") return false
    val host = uri.host?.lowercase() ?: return false
    return ALLOWED_YOUTUBE_HOSTS.any { allowed ->
        host == allowed || host.endsWith(".$allowed")
    }
}

fun buildYouTubeUrl(query: String, musicMode: Boolean): String {
    val clean = query.trim()
    val host = if (musicMode) "https://music.youtube.com" else "https://m.youtube.com"
    return if (clean.isEmpty()) {
        "$host/"
    } else if (musicMode) {
        "$host/search?q=${Uri.encode(clean)}"
    } else {
        "$host/results?search_query=${Uri.encode(clean)}"
    }
}

fun buildYouTubeWatchUrl(videoId: String, musicMode: Boolean): String {
    val encoded = Uri.encode(videoId)
    return if (musicMode) {
        "https://music.youtube.com/watch?v=$encoded"
    } else {
        "https://www.youtube-nocookie.com/embed/$encoded?autoplay=1&playsinline=1&rel=0&modestbranding=1"
    }
}

private fun extractYouTubeVideoId(url: String): String? {
    val uri = try {
        Uri.parse(url)
    } catch (_: Exception) {
        return null
    }
    val host = uri.host?.lowercase() ?: return null
    return when {
        host.contains("youtu.be") -> uri.lastPathSegment?.takeIf { it.length >= 6 }
        host.contains("youtube.com") || host.contains("youtube-nocookie.com") -> {
            uri.getQueryParameter("v")?.takeIf { it.length >= 6 }
                ?: when (uri.pathSegments.firstOrNull()) {
                    "shorts", "embed" -> uri.pathSegments.getOrNull(1)?.takeIf { it.length >= 6 }
                    else -> null
                }
        }
        else -> null
    }
}

private fun cleanYouTubePageTitle(rawTitle: String?): String {
    return rawTitle.orEmpty()
        .removeSuffix(" - YouTube Music")
        .removeSuffix(" - YouTube")
        .trim()
        .ifBlank { "YouTube Track" }
}

private fun safelyDestroyWebView(webView: WebView?) {
    webView ?: return
    try {
        webView.stopLoading()
        webView.loadUrl("about:blank")
        webView.onPause()
        webView.removeAllViews()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
    } catch (_: Exception) {
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeBrowserScreen(
    initialQuery: String,
    initialVideoId: String?,
    preferMusicMode: Boolean,
    playlists: List<PlaylistSummary>,
    contentPadding: PaddingValues,
    onToggleMusicMode: (Boolean) -> Unit,
    onRecordSearch: (String) -> Unit,
    onSaveTrack: (videoId: String, title: String, artist: String, playlistId: String?, saveToLiked: Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    downloads: List<YtDlpDownload> = emptyList(),
    onDownloadAudio: (videoId: String, title: String?, artist: String?, playlistId: String?) -> Unit = { _, _, _, _ -> },
) {
    val context = LocalContext.current
    var musicMode by remember(preferMusicMode) { mutableStateOf(preferMusicMode) }
    var searchText by remember(initialQuery) { mutableStateOf(initialQuery) }
    val startUrl = remember(initialQuery, initialVideoId, preferMusicMode) {
        if (!initialVideoId.isNullOrBlank()) {
            buildYouTubeWatchUrl(initialVideoId, preferMusicMode)
        } else {
            buildYouTubeUrl(initialQuery, preferMusicMode)
        }
    }
    var currentUrl by remember(startUrl) { mutableStateOf(startUrl) }
    var currentPageTitle by remember { mutableStateOf("") }
    var detectedVideoId by remember(initialVideoId) { mutableStateOf(initialVideoId) }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var rendererCrashed by remember { mutableStateOf(false) }
    var webViewInstanceKey by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }

    BackHandler {
        val wv = webViewRef
        if (!rendererCrashed && wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onClose()
        }
    }

    DisposableEffect(webViewInstanceKey) {
        onDispose {
            val wv = webViewRef
            webViewRef = null
            safelyDestroyWebView(wv)
        }
    }

    fun navigateToUrl(target: String) {
        currentUrl = target
        detectedVideoId = extractYouTubeVideoId(target)
        if (rendererCrashed) {
            rendererCrashed = false
            isLoading = true
            webViewInstanceKey++
        } else {
            webViewRef?.loadUrl(target)
        }
    }

    fun navigateToQuery(query: String, targetMusicMode: Boolean = musicMode) {
        val clean = query.trim()
        if (clean.isNotEmpty()) onRecordSearch(clean)
        navigateToUrl(buildYouTubeUrl(clean, targetMusicMode))
    }

    fun switchMode(newMusicMode: Boolean) {
        if (musicMode == newMusicMode) return
        musicMode = newMusicMode
        onToggleMusicMode(newMusicMode)
        val activeVid = detectedVideoId
        if (!activeVid.isNullOrBlank()) {
            navigateToUrl(buildYouTubeWatchUrl(activeVid, newMusicMode))
        } else {
            navigateToUrl(buildYouTubeUrl(searchText, newMusicMode))
        }
    }

    fun reloadWebView() {
        if (rendererCrashed) {
            rendererCrashed = false
            isLoading = true
            webViewInstanceKey++
        } else {
            webViewRef?.reload()
        }
    }

    fun openExternalBrowser() {
        val activeVid = detectedVideoId
        val targetUrl = if (currentUrl.contains("/embed/") && !activeVid.isNullOrBlank()) {
            "https://www.youtube.com/watch?v=${Uri.encode(activeVid)}"
        } else {
            currentUrl
        }
        val uri = Uri.parse(targetUrl)
        if (uri.scheme?.lowercase() == "https") {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (_: Exception) {
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            ),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 2.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Row 1: Close + Search bar + Refresh
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("youtube_browser_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        placeholder = {
                            Text(if (musicMode) "Search YouTube Music…" else "Search YouTube…")
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = stringResource(R.string.cd_search),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.tertiary,
                            )
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { navigateToQuery(searchText) }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("youtube_browser_search_input"),
                    )

                    IconButton(
                        onClick = ::reloadWebView,
                        modifier = Modifier.testTag("youtube_browser_refresh"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reload page",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    IconButton(
                        onClick = ::openExternalBrowser,
                        modifier = Modifier.testTag("youtube_browser_external"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInBrowser,
                            contentDescription = "Open in external browser",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Row 2: Navigation + YouTube / YT Music Toggle + Save Link + Open External
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { webViewRef?.goBack() },
                            enabled = !rendererCrashed && canGoBack,
                            modifier = Modifier.size(40.dp).testTag("youtube_browser_back"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        IconButton(
                            onClick = { webViewRef?.goForward() },
                            enabled = !rendererCrashed && canGoForward,
                            modifier = Modifier.size(40.dp).testTag("youtube_browser_forward"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Go forward",
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    // YouTube / YT Music segmented toggle
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            ModeTogglePill(
                                label = "YouTube",
                                icon = Icons.Filled.PlayCircle,
                                selected = !musicMode,
                                onClick = { switchMode(false) },
                                tag = "youtube_mode_video",
                            )
                            ModeTogglePill(
                                label = "YT Music",
                                icon = Icons.Filled.LibraryMusic,
                                selected = musicMode,
                                onClick = { switchMode(true) },
                                tag = "youtube_mode_music",
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val currentVideo = detectedVideoId
                        val currentTask = currentVideo?.let { vid -> downloads.firstOrNull { it.id == vid } }
                        IconButton(
                            onClick = {
                                if (currentVideo != null && currentTask?.status?.isActive != true) {
                                    onDownloadAudio(currentVideo, currentPageTitle.takeIf { it.isNotBlank() && it != "YouTube Track" }, null, null)
                                }
                            },
                            enabled = !currentVideo.isNullOrBlank(),
                            modifier = Modifier.testTag("youtube_browser_download_button"),
                        ) {
                            DownloadStateIcon(task = currentTask, enabled = !currentVideo.isNullOrBlank())
                        }
                        IconButton(
                            onClick = { showSaveDialog = true },
                            enabled = !detectedVideoId.isNullOrBlank(),
                            modifier = Modifier.testTag("youtube_browser_save_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdd,
                                contentDescription = "Save current YouTube song",
                                tint = if (!detectedVideoId.isNullOrBlank()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                },
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = isLoading && !rendererCrashed) {
                    LinearProgressIndicator(
                        progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                    )
                }
            }
        }

        // Embedded Chromium WebView or graceful crash recovery card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFF0F0F0F)),
            contentAlignment = Alignment.Center,
        ) {
            if (rendererCrashed) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.1f)),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = "Browser renderer paused",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "The embedded Chromium tab ran out of memory or stopped. Reload it here or open YouTube in your device browser.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = ::reloadWebView,
                                modifier = Modifier.testTag("youtube_browser_retry"),
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reload")
                            }
                            OutlinedButton(
                                onClick = ::openExternalBrowser,
                                modifier = Modifier.testTag("youtube_browser_open_external_fallback"),
                            ) {
                                Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Browser")
                            }
                        }
                    }
                }
            } else {
                key(webViewInstanceKey) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("youtube_webview"),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                setBackgroundColor(android.graphics.Color.parseColor("#0F0F0F"))
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_BOUND, true)
                                }
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    mediaPlaybackRequiresUserGesture = false
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    cacheMode = WebSettings.LOAD_DEFAULT
                                    setSupportMultipleWindows(false)
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean {
                                        val uri = request?.url ?: return true
                                        if (isAllowedInAppUrl(uri)) {
                                            return false
                                        }
                                        if (uri.scheme?.lowercase() == "https") {
                                            try {
                                                ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                            } catch (_: Exception) {
                                            }
                                        }
                                        return true
                                    }

                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        isLoading = true
                                        if (url != null && url != "about:blank") {
                                            currentUrl = url
                                            detectedVideoId = extractYouTubeVideoId(url)
                                        }
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoading = false
                                        if (url != null && url != "about:blank") {
                                            currentUrl = url
                                            detectedVideoId = extractYouTubeVideoId(url)
                                        }
                                        currentPageTitle = cleanYouTubePageTitle(view?.title)
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                    }

                                    override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                        if (url != null && url != "about:blank") {
                                            currentUrl = url
                                            detectedVideoId = extractYouTubeVideoId(url)
                                        }
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?,
                                    ): Boolean {
                                        isLoading = false
                                        if (view != null && view == webViewRef) {
                                            webViewRef = null
                                            safelyDestroyWebView(view)
                                        }
                                        rendererCrashed = true
                                        return true
                                    }
                                }
                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        progress = newProgress
                                        if (newProgress >= 100) isLoading = false
                                    }

                                    override fun onReceivedTitle(view: WebView?, title: String?) {
                                        currentPageTitle = cleanYouTubePageTitle(title)
                                    }
                                }
                                webViewRef = this
                                loadUrl(currentUrl)
                            }
                        },
                    )
                }
                DownloadStatusPill(
                    task = downloads.firstOrNull { it.status.isActive },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp),
                )
            }
        }
    }

    // Save current YouTube song dialog
    val activeVideoId = detectedVideoId
    if (showSaveDialog && !activeVideoId.isNullOrBlank()) {
        SaveYouTubeTrackDialog(
            initialTitle = currentPageTitle.ifBlank { searchText.ifBlank { "YouTube Track" } },
            playlists = playlists,
            onDismiss = { showSaveDialog = false },
            onConfirm = { title, artist, playlistId, saveToLiked, downloadAudio ->
                onSaveTrack(activeVideoId, title, artist, playlistId, saveToLiked)
                if (downloadAudio) onDownloadAudio(activeVideoId, title, artist, null)
                showSaveDialog = false
            },
        )
    }
}

@Composable
private fun ModeTogglePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.tertiary else Color.Transparent,
        modifier = Modifier
            .testTag(tag)
            .semantics {
                this.selected = selected
                role = Role.Tab
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SaveYouTubeTrackDialog(
    initialTitle: String,
    playlists: List<PlaylistSummary>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, artist: String, playlistId: String?, saveToLiked: Boolean, downloadAudio: Boolean) -> Unit,
) {
    var title by remember { mutableStateOf(initialTitle) }
    var artist by remember { mutableStateOf("YouTube Artist") }
    var saveToLiked by remember { mutableStateOf(true) }
    var downloadAudio by remember { mutableStateOf(true) }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(text = "Save YouTube Song", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Song title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artist or channel") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { saveToLiked = !saveToLiked }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = saveToLiked,
                        onCheckedChange = { saveToLiked = it },
                    )
                    Text("Save to Liked Songs", style = MaterialTheme.typography.bodyMedium)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { downloadAudio = !downloadAudio }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = downloadAudio,
                        onCheckedChange = { downloadAudio = it },
                        modifier = Modifier.testTag("save_youtube_download_checkbox"),
                    )
                    Column {
                        Text("Download audio for offline", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Uses yt-dlp · plays without internet",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (playlists.isNotEmpty()) {
                    Text(
                        text = "Also add to playlist (optional):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 150.dp)) {
                        items(playlists, key = { it.id }) { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedPlaylistId = if (selectedPlaylistId == pl.id) null else pl.id
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = selectedPlaylistId == pl.id,
                                    onClick = {
                                        selectedPlaylistId = if (selectedPlaylistId == pl.id) null else pl.id
                                    },
                                )
                                Text(
                                    text = pl.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, artist, selectedPlaylistId, saveToLiked, downloadAudio) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("save_youtube_confirm"),
            ) {
                Text(if (downloadAudio) "Save & Download" else "Save Link")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun DownloadStateIcon(task: YtDlpDownload?, enabled: Boolean) {
    when {
        task != null && task.status.isActive -> Box(contentAlignment = Alignment.Center) {
            if (task.status == DownloadStatus.DOWNLOADING && task.progress >= 0f) {
                CircularProgressIndicator(
                    progress = { task.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.White.copy(alpha = 0.12f),
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Icon(
                imageVector = Icons.Filled.Download,
                contentDescription = stringResource(R.string.cd_download),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(12.dp),
            )
        }
        task?.status == DownloadStatus.COMPLETED -> Icon(
            imageVector = Icons.Filled.DownloadDone,
            contentDescription = "Downloaded",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(21.dp),
        )
        else -> Icon(
            imageVector = Icons.Filled.Download,
            contentDescription = stringResource(R.string.cd_download),
            tint = if (enabled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            },
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun DownloadStatusPill(task: YtDlpDownload?, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible = task != null, modifier = modifier.zIndex(1f)) {
        val current = task ?: return@AnimatedVisibility
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.96f),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            tonalElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                val pct = if (current.status == DownloadStatus.DOWNLOADING && current.progress >= 0f) {
                    " · ${(current.progress * 100).toInt()}%"
                } else ""
                Text(
                    text = "Downloading ${current.title}$pct",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 260.dp),
                )
            }
        }
    }
}
