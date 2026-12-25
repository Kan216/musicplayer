package com.example.data.download

import android.app.Notification
import android.content.Context
import android.os.Environment
import android.util.Log
import com.example.data.local.AudioSourceType
import com.example.data.repository.MusicRepository
import com.example.data.repository.youTubeSongId
import com.example.data.repository.youTubeThumbnailUrl
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

enum class EngineState { IDLE, INITIALIZING, UPDATING, READY, ERROR }

data class YtDlpEngineStatus(
    val state: EngineState = EngineState.IDLE,
    val version: String? = null,
    val message: String? = null,
)

enum class DownloadStatus { QUEUED, FETCHING_INFO, DOWNLOADING, SAVING, COMPLETED, FAILED, CANCELED;

    val isActive: Boolean get() = this == QUEUED || this == FETCHING_INFO || this == DOWNLOADING || this == SAVING
}

data class YtDlpDownload(
    val id: String,
    val url: String,
    val isYouTube: Boolean,
    val title: String,
    val artist: String? = null,
    val thumbnailUrl: String? = null,
    val playlistId: String? = null,
    /** True when title/artist were entered by the user and must not be replaced by yt-dlp metadata. */
    val hasUserMetadata: Boolean = false,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    /** 0f..1f, or -1f when unknown. */
    val progress: Float = -1f,
    val etaSeconds: Long = -1L,
    val error: String? = null,
    /** Copyable technical report, set when a download failed inside yt-dlp. */
    val errorDetails: String? = null,
    /** 1 for the first try; higher while YouTube refused and another method is being tried. */
    val attempt: Int = 1,
    /** The internet dropped out; the download continues by itself when it is back. */
    val waitingForNetwork: Boolean = false,
    val songId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

enum class EnqueueResult { STARTED, ALREADY_ACTIVE, INVALID_LINK }

/** A user-facing message; [retryTaskId] is set when the message reports a failed download. */
data class DownloadEvent(val message: String, val retryTaskId: String? = null)

/**
 * Downloads audio with yt-dlp (via youtubedl-android's embedded Python runtime) and registers the
 * result in the music library. Lives in the application scope so downloads continue while the user
 * navigates around the app.
 */
class YtDlpDownloadManager(
    context: Context,
    private val repository: MusicRepository,
    private val scope: CoroutineScope,
) {
    private val appContext = context.applicationContext
    private val notifier = DownloadNotifier(appContext)
    private val networkGate = NetworkGate(appContext)
    private val prefs = appContext.getSharedPreferences("ytdlp_engine", Context.MODE_PRIVATE)

    private val _engine = MutableStateFlow(YtDlpEngineStatus())
    val engine: StateFlow<YtDlpEngineStatus> = _engine.asStateFlow()

    private val _downloads = MutableStateFlow<List<YtDlpDownload>>(emptyList())
    val downloads: StateFlow<List<YtDlpDownload>> = _downloads.asStateFlow()

    private val _messages = MutableSharedFlow<DownloadEvent>(extraBufferCapacity = 8)
    val messages: SharedFlow<DownloadEvent> = _messages.asSharedFlow()

    private val engineReady = CompletableDeferred<Boolean>()
    private val warmUpStarted = AtomicBoolean(false)
    private val engineMutex = Mutex()
    private val parallelDownloads = Semaphore(MAX_PARALLEL_DOWNLOADS)
    private val jobs = ConcurrentHashMap<String, Job>()

    /** Where youtubedl-android installs yt-dlp. */
    private val engineFile =
        File(appContext.noBackupFilesDir, "${YoutubeDL.baseName}/${YoutubeDL.ytdlpDirName}/${YoutubeDL.ytdlpBin}")

    private val outputDir: File by lazy {
        val base = appContext.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: File(appContext.filesDir, "music")
        File(base, "youtube").apply { mkdirs() }
    }

    /** Unpacks the Python runtime (first launch only) and refreshes yt-dlp if it is stale. */
    fun warmUp() {
        if (!warmUpStarted.compareAndSet(false, true)) return
        _engine.value = YtDlpEngineStatus(EngineState.INITIALIZING, message = "Preparing yt-dlp…")
        scope.launch(Dispatchers.IO) {
            val ok = try {
                YoutubeDL.getInstance().init(appContext)
                true
            } catch (t: Throwable) {
                Log.e(TAG, "yt-dlp init failed", t)
                _engine.value = YtDlpEngineStatus(EngineState.ERROR, message = "yt-dlp could not start: ${t.shortMessage()}")
                false
            }
            if (ok) {
                _engine.value = YtDlpEngineStatus(EngineState.READY, version = currentVersion())
                val lastUpdate = prefs.getLong(KEY_LAST_UPDATE, 0L)
                if (engineIsOutdated() || System.currentTimeMillis() - lastUpdate > AUTO_UPDATE_INTERVAL_MS) {
                    // YouTube changes often; an old yt-dlp is the #1 cause of failed downloads.
                    runUpdate(userInitiated = false)
                }
            }
            engineReady.complete(ok)
        }
    }

    /** Updates yt-dlp to the latest stable release. */
    fun updateEngine() {
        warmUp()
        scope.launch(Dispatchers.IO) {
            if (!engineReady.await()) {
                _messages.tryEmit(DownloadEvent("yt-dlp is not available on this device"))
                return@launch
            }
            runUpdate(userInitiated = true)
        }
    }

    private suspend fun runUpdate(userInitiated: Boolean) = engineMutex.withLock {
        if (_downloads.value.any { it.status.isActive && it.status != DownloadStatus.QUEUED }) {
            if (userInitiated) _messages.tryEmit(DownloadEvent("Finish or cancel active downloads before updating"))
            return@withLock
        }
        val before = _engine.value
        _engine.value = before.copy(state = EngineState.UPDATING, message = "Updating yt-dlp…")
        try {
            forgetWrongVersionRecord()
            val status = YoutubeDL.getInstance().updateYoutubeDL(appContext, YoutubeDL.UpdateChannel.STABLE)
            prefs.edit().putLong(KEY_LAST_UPDATE, System.currentTimeMillis()).apply()
            val version = currentVersion()
            _engine.value = YtDlpEngineStatus(EngineState.READY, version = version)
            if (userInitiated) {
                _messages.tryEmit(DownloadEvent(
                    if (status == YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE) "yt-dlp is up to date ($version)"
                    else "yt-dlp updated to $version"
                ))
            }
        } catch (t: Throwable) {
            Log.w(TAG, "yt-dlp update failed", t)
            _engine.value = YtDlpEngineStatus(EngineState.READY, version = currentVersion())
            if (userInitiated) _messages.tryEmit(DownloadEvent("Couldn't update yt-dlp: ${t.shortMessage()}"))
        }
    }

    /** The version of the yt-dlp file that actually runs, not the one the library remembers. */
    private fun currentVersion(): String? = YtDlpBinary.readVersion(engineFile) ?: recordedVersion()

    private fun recordedVersion(): String? =
        runCatching { YoutubeDL.getInstance().version(appContext) }.getOrNull().let(YouTubeAttempts::cleanVersion)

    private fun engineIsOutdated(): Boolean {
        val installed = YtDlpBinary.readVersion(engineFile)
        val today = SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date())
        return YtDlpBinary.isOlderThanRecorded(installed, recordedVersion()) || YtDlpBinary.isOutdated(installed, today)
    }

    /**
     * The library skips an update when its recorded version equals the latest release, even if the
     * file is older (see [YtDlpBinary]). Dropping the wrong record makes it download again.
     */
    private fun forgetWrongVersionRecord() {
        val installed = YtDlpBinary.readVersion(engineFile)
        if (!YtDlpBinary.isOlderThanRecorded(installed, recordedVersion())) return
        Log.w(TAG, "yt-dlp file is $installed but ${recordedVersion()} is recorded; reinstalling")
        appContext.getSharedPreferences(LIBRARY_PREFS, Context.MODE_PRIVATE).edit()
            .remove("dlpVersion")
            .remove("dlpVersionName")
            .commit()
    }

    /**
     * Queues a download. [titleHint]/[artistHint] are used until yt-dlp has fetched real metadata
     * (and as the final values when supplied by the user).
     */
    fun enqueue(
        input: String,
        titleHint: String? = null,
        artistHint: String? = null,
        playlistId: String? = null,
    ): EnqueueResult {
        val link = MediaLinks.normalize(input) ?: return EnqueueResult.INVALID_LINK
        val existing = _downloads.value.firstOrNull { it.id == link.id }
        if (existing != null && existing.status.isActive) return EnqueueResult.ALREADY_ACTIVE

        val task = YtDlpDownload(
            id = link.id,
            url = link.url,
            isYouTube = link.isYouTube,
            title = titleHint?.takeIf { it.isNotBlank() } ?: if (link.isYouTube) "YouTube audio" else link.url,
            artist = artistHint?.takeIf { it.isNotBlank() },
            thumbnailUrl = if (link.isYouTube) youTubeThumbnailUrl(link.id) else null,
            playlistId = playlistId,
            hasUserMetadata = !titleHint.isNullOrBlank() && !artistHint.isNullOrBlank(),
        )
        _downloads.update { list -> listOf(task) + list.filterNot { it.id == task.id } }
        warmUp()
        jobs[task.id] = scope.launch(Dispatchers.IO) { runDownload(task) }
        DownloadService.start(appContext)
        return EnqueueResult.STARTED
    }

    fun serviceNotification(active: Int): Notification = notifier.service(active)

    /** Shows the download as waiting, then returns once the internet is usable (or after a minute). */
    private suspend fun waitForNetwork(id: String, retry: Int) {
        Log.i(TAG, "No internet for $id, waiting (retry $retry)")
        updateTask(id) { it.copy(waitingForNetwork = true, progress = -1f, etaSeconds = -1L) }
        _downloads.value.firstOrNull { it.id == id }?.let(notifier::showProgress)
        delay(NETWORK_RETRY_DELAY_MS * retry)
        networkGate.await(NETWORK_WAIT_MS)
        updateTask(id) { it.copy(waitingForNetwork = false) }
    }

    fun cancel(id: String) {
        runCatching { YoutubeDL.getInstance().destroyProcessById(id) }
        jobs.remove(id)?.cancel()
        updateTask(id) { it.copy(status = DownloadStatus.CANCELED, progress = -1f) }
        notifier.cancel(id)
    }

    fun retry(id: String) {
        val task = _downloads.value.firstOrNull { it.id == id } ?: return
        if (task.hasUserMetadata) {
            enqueue(task.url, task.title, task.artist, task.playlistId)
        } else {
            enqueue(task.url, playlistId = task.playlistId)
        }
    }

    fun dismiss(id: String) {
        val task = _downloads.value.firstOrNull { it.id == id } ?: return
        if (task.status.isActive) cancel(id)
        _downloads.update { list -> list.filterNot { it.id == id } }
        notifier.cancel(id)
    }

    fun clearFinished() {
        val finished = _downloads.value.filterNot { it.status.isActive }
        finished.forEach { notifier.cancel(it.id) }
        _downloads.update { list -> list.filter { it.status.isActive } }
    }

    private suspend fun runDownload(initial: YtDlpDownload) {
        val id = initial.id
        try {
            notifier.showProgress(initial)
            if (!engineReady.await()) {
                fail(id, _engine.value.message ?: "yt-dlp is not available on this device")
                return
            }

            // Already downloaded? Just point at the existing track.
            if (initial.isYouTube) {
                val existingSong = repository.getSong(youTubeSongId(id))
                val path = existingSong?.localUri?.removePrefix("file://")
                if (existingSong?.sourceType == AudioSourceType.YOUTUBE_DOWNLOAD && path != null && File(path).exists()) {
                    updateTask(id) {
                        it.copy(status = DownloadStatus.COMPLETED, progress = 1f, songId = existingSong.id, title = existingSong.title)
                    }
                    notifier.cancel(id)
                    _messages.tryEmit(DownloadEvent("\"${existingSong.title}\" is already downloaded"))
                    return
                }
            }

            parallelDownloads.withPermit {
                // The update at launch may have failed (e.g. offline). An old yt-dlp gets refused, so try again.
                if (initial.isYouTube && engineIsOutdated()) runUpdate(userInitiated = false)
                engineMutex.withLock { /* wait for any running update to finish */ }

                // 1. Metadata
                updateTask(id) { it.copy(status = DownloadStatus.FETCHING_INFO) }
                val preferred = YouTubeAttempt.parse(prefs.getString(KEY_PREFERRED_ATTEMPT, null))
                val infoAttempts = if (initial.isYouTube) YouTubeAttempts.order(preferred).take(2) else listOf(YouTubeAttempts.DEFAULT)
                val info = infoAttempts.firstNotNullOfOrNull { attempt ->
                    currentCoroutineContext().ensureActive()
                    try {
                        NetworkErrors.retrying(MAX_NETWORK_RETRIES, { waitForNetwork(id, it) }) {
                            YoutubeDL.getInstance().getInfo(
                                YoutubeDLRequest(initial.url).addOption("--no-playlist").also { it.applyAttempt(attempt) }
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (t: Throwable) {
                        if (t is YoutubeDL.CanceledException) throw CancellationException("canceled")
                        // Still offline after waiting: the download itself can't work either.
                        if (NetworkErrors.isNetworkError(t.message)) throw t
                        Log.w(TAG, "getInfo failed for ${initial.url} (${attempt.label})", t)
                        null
                    }
                }

                val uploader = MediaLinks.cleanUploader(info?.uploader)
                val rawTitle = info?.title ?: info?.fulltitle
                val (parsedTitle, parsedArtist) = when {
                    initial.hasUserMetadata -> initial.title to initial.artist
                    rawTitle == null -> initial.title to initial.artist
                    info?.uploader?.endsWith(" - Topic") == true -> rawTitle to uploader
                    else -> MediaLinks.splitTitle(rawTitle)
                }
                val artist = initial.artist ?: parsedArtist ?: uploader ?: "YouTube"
                val thumbUrl = info?.thumbnail ?: initial.thumbnailUrl
                val durationMs = (info?.duration ?: 0).toLong() * 1000L
                updateTask(id) {
                    it.copy(
                        title = parsedTitle,
                        artist = artist,
                        thumbnailUrl = thumbUrl,
                        status = DownloadStatus.DOWNLOADING,
                        progress = 0f,
                    )
                }

                // 2. Audio stream. Prefer formats ExoPlayer plays natively so no ffmpeg is needed.
                // If YouTube refuses (403 etc.), ask again in other ways; see YouTubeAttempts.
                val stem = id.replace(Regex("[^A-Za-z0-9_-]"), "_")
                val attempts = if (initial.isYouTube) YouTubeAttempts.order(preferred) else listOf(YouTubeAttempts.DEFAULT)
                val result = YouTubeAttempts.run(attempts) { index, attempt ->
                    // Canceling between two attempts has no yt-dlp process to kill, so check here.
                    currentCoroutineContext().ensureActive()
                    if (index > 0) {
                        Log.i(TAG, "Retrying ${initial.url} with ${attempt.label}")
                        updateTask(id) { it.copy(progress = -1f, etaSeconds = -1L, attempt = index + 1) }
                    }
                    NetworkErrors.retrying(MAX_NETWORK_RETRIES, { waitForNetwork(id, it) }) {
                        outputDir.listFiles { f -> f.name.startsWith("$stem.") }?.forEach { it.delete() }
                        val request = YoutubeDLRequest(initial.url)
                            .addOption("--no-playlist")
                            .addOption("-f", "bestaudio[ext=m4a]/bestaudio[acodec=opus]/bestaudio/best[height<=480]")
                            .addOption("-o", "${outputDir.absolutePath}/$stem.%(ext)s")
                            .addOption("--no-mtime")
                            .addOption("--no-continue")
                            .addOption("--retries", 3)
                            .addOption("--fragment-retries", 3)
                        request.applyAttempt(attempt)
                        var lastReported = -1f
                        var lastNotifyAt = 0L
                        // Throws YoutubeDLException when yt-dlp fails.
                        YoutubeDL.getInstance().execute(request, id) { pct, eta, _ ->
                            val fraction = (pct / 100f).coerceIn(0f, 1f)
                            if (fraction - lastReported >= 0.01f || fraction >= 1f) {
                                lastReported = fraction
                                updateTask(id) { it.copy(progress = fraction, etaSeconds = eta) }
                                val now = System.currentTimeMillis()
                                if (now - lastNotifyAt > 750L) {
                                    lastNotifyAt = now
                                    _downloads.value.firstOrNull { it.id == id }?.let(notifier::showProgress)
                                }
                            }
                        }
                    }
                }
                when (result) {
                    is AttemptResult.Success ->
                        if (initial.isYouTube) prefs.edit().putString(KEY_PREFERRED_ATTEMPT, result.attempt.key).apply()
                    is AttemptResult.Failure -> {
                        val report = YouTubeAttempts.report(currentVersion(), result.failures)
                        Log.w(TAG, "Download failed for ${initial.url}\n$report")
                        updateTask(id) { it.copy(errorDetails = report) }
                        val mainError = YouTubeAttempts.mainError(result.failures)
                        fail(
                            id,
                            if (YouTubeAttempts.isRetryable(mainError) && engineIsOutdated()) {
                                "yt-dlp is out of date and couldn't update. Check your connection and tap Update yt-dlp."
                            } else {
                                describeError(mainError)
                            },
                        )
                        return@withPermit
                    }
                }

                // 3. Register in the library
                updateTask(id) { it.copy(status = DownloadStatus.SAVING, progress = 1f) }
                val audioFile = outputDir.listFiles { f ->
                    f.name.startsWith("$stem.") && !f.name.endsWith(".part") && !f.name.endsWith(".ytdl") &&
                        !f.name.endsWith(".jpg")
                }?.maxByOrNull { it.lastModified() }
                if (audioFile == null || audioFile.length() == 0L) {
                    fail(id, "Download finished but no audio file was produced")
                    return@withPermit
                }
                val thumbFile = thumbUrl?.let { downloadThumbnail(it, File(outputDir, "$stem.jpg")) }
                val song = repository.saveDownloadedTrack(
                    mediaId = id,
                    isYouTubeVideo = initial.isYouTube,
                    title = parsedTitle,
                    artistName = artist,
                    durationMs = durationMs,
                    audioFile = audioFile,
                    thumbnailFile = thumbFile,
                    fallbackThumbnailUrl = thumbUrl,
                    playlistId = initial.playlistId,
                )
                updateTask(id) { it.copy(status = DownloadStatus.COMPLETED, songId = song.id, title = song.title) }
                _downloads.value.firstOrNull { it.id == id }?.let(notifier::showCompleted)
                _messages.tryEmit(DownloadEvent("Downloaded \"${song.title}\""))
            }
        } catch (e: CancellationException) {
            updateTask(id) { if (it.status.isActive) it.copy(status = DownloadStatus.CANCELED) else it }
            notifier.cancel(id)
        } catch (t: YoutubeDL.CanceledException) {
            updateTask(id) { it.copy(status = DownloadStatus.CANCELED) }
            notifier.cancel(id)
        } catch (t: Throwable) {
            Log.e(TAG, "Download failed for ${initial.url}", t)
            fail(id, describeError(t.message))
        } finally {
            // Only forget our own job: a retry may already have registered a newer one.
            currentCoroutineContext()[Job]?.let { jobs.remove(id, it) }
        }
    }

    private fun YoutubeDLRequest.applyAttempt(attempt: YouTubeAttempt) {
        if (attempt.client != null) addOption("--extractor-args", "youtube:player_client=${attempt.client}")
        if (attempt.forceIpv4) addOption("--force-ipv4")
    }

    private fun fail(id: String, message: String) {
        updateTask(id) { it.copy(status = DownloadStatus.FAILED, error = message, progress = -1f, waitingForNetwork = false) }
        _downloads.value.firstOrNull { it.id == id }?.let(notifier::showFailed)
        _messages.tryEmit(DownloadEvent("Download failed: $message", retryTaskId = id))
    }

    private fun updateTask(id: String, transform: (YtDlpDownload) -> YtDlpDownload) {
        _downloads.update { list -> list.map { if (it.id == id) transform(it) else it } }
    }

    private suspend fun downloadThumbnail(url: String, target: File): File? = withContext(Dispatchers.IO) {
        runCatching {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = true
            }
            try {
                if (connection.responseCode !in 200..299) return@runCatching null
                connection.inputStream.use { input -> target.outputStream().use { input.copyTo(it) } }
                target.takeIf { it.length() > 0L }
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    private suspend fun describeError(raw: String?): String {
        if (!NetworkErrors.isNetworkError(raw)) return friendlyError(raw)
        return when (networkGate.await(1_000L)) {
            NetworkAccess.BLOCKED -> "Your phone is blocking Sonora's internet, probably to save battery. Turn off power saving and retry."
            NetworkAccess.OFFLINE -> "No internet connection. Reconnect and retry."
            NetworkAccess.AVAILABLE -> "Couldn't reach YouTube. Check your connection (or VPN / ad blocker) and retry."
        }
    }

    private fun friendlyError(raw: String?): String {
        val text = raw.orEmpty()
        val errorLine = text.lineSequence().map { it.trim() }.lastOrNull { it.startsWith("ERROR:") }
            ?.removePrefix("ERROR:")?.trim()
            ?: text.lineSequence().map { it.trim() }.lastOrNull { it.isNotEmpty() }
            ?: "Unknown error"
        return when {
            errorLine.contains("Sign in to confirm", ignoreCase = true) ->
                "YouTube asked for a sign-in check. Update yt-dlp and try again later."
            errorLine.contains("Private video", ignoreCase = true) -> "This video is private"
            errorLine.contains("Video unavailable", ignoreCase = true) -> "This video is unavailable"
            errorLine.contains("HTTP Error 403") ->
                "YouTube refused the download (403). See Details."
            // Drop yt-dlp's "[youtube] id:" prefix and Python cause; Details has the full text.
            else -> errorLine.replace(Regex("^\\[[^]]+] \\S+: "), "").substringBefore(" (caused by").take(120)
        }
    }

    private fun Throwable.shortMessage(): String =
        (message ?: javaClass.simpleName).lineSequence().firstOrNull().orEmpty().take(120)

    companion object {
        private const val TAG = "YtDlpDownloads"
        /** Preferences file of youtubedl-android itself. */
        private const val LIBRARY_PREFS = "youtubedl-android"
        private const val KEY_LAST_UPDATE = "last_update_at"
        private const val KEY_PREFERRED_ATTEMPT = "preferred_attempt"
        private const val AUTO_UPDATE_INTERVAL_MS = 3L * 24 * 60 * 60 * 1000
        private const val MAX_PARALLEL_DOWNLOADS = 2
        private const val MAX_NETWORK_RETRIES = 3
        private const val NETWORK_RETRY_DELAY_MS = 2_000L
        private const val NETWORK_WAIT_MS = 60_000L
    }
}
