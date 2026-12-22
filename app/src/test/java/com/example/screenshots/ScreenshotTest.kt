package com.example.screenshots

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import android.graphics.Canvas
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.theme.SonoraTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the main screens from fake data and writes PNGs to app/build/screenshots so CI can
 * upload them as an artifact (Phase 0 of docs/UX_IMPROVEMENT_PLAN.md). Every screen is captured
 * at the default font scale and at 2x (WCAG 1.4.4 resize text), and each capture also checks that
 * every clickable node has something TalkBack can read.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class ScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
    private val reportFile = File(outDir, "a11y-report.txt")

    private val noop: () -> Unit = {}
    private val pad = PaddingValues()

    @Test fun home() = shoot("home") {
        HomeScreen(
            songs = SampleData.songs, recentlyPlayed = SampleData.songs.take(4), playlists = SampleData.playlists,
            likedSongIds = setOf("s1", "s2"), playbackState = SampleData.playback,
            onPlaySong = { _, _ -> }, onTogglePlayPause = noop, onOpenPlaylist = {}, onOpenLikedSongs = noop,
            onOpenExplore = noop, onLikeToggle = {}, onTrackMoreClick = {}, onOpenSettings = noop, contentPadding = pad,
        )
    }

    @Test fun explore() = shoot("explore") {
        ExploreScreen(
            query = "", recentYouTubeSearches = listOf("lofi beats", "synthwave mix"), onQueryChange = {},
            onSearchOnYouTube = {}, onRemoveRecentSearch = {}, onClearRecentSearches = noop, songs = SampleData.songs,
            artists = SampleData.artists, likedSongIds = emptySet(), playbackState = SampleData.playback,
            onPlaySong = { _, _ -> }, onArtistClick = {}, onLikeToggle = {}, onTrackMoreClick = {}, contentPadding = pad,
        )
    }

    @Test fun library() = shoot("library") {
        LibraryScreen(
            songs = SampleData.songs, likedSongs = SampleData.songs.take(2), likedSongIds = setOf("s0", "s1"),
            playlists = SampleData.playlists, albums = SampleData.albums, artists = SampleData.artists,
            playbackState = SampleData.playback, onPlaySong = { _, _ -> }, onOpenPlaylist = {}, onOpenAlbum = {},
            onOpenArtist = {}, onCreatePlaylistClick = noop, onImportAudioClick = noop, onLikeToggle = {},
            onTrackMoreClick = {}, contentPadding = pad,
        )
    }

    @Test fun downloads() = shoot("downloads") {
        DownloadsScreen(
            songs = SampleData.songs, likedSongIds = emptySet(), playbackState = SampleData.playback,
            downloads = SampleData.downloads, engineStatus = SampleData.engine, onDownloadLink = { true },
            onCancelDownload = {}, onRetryDownload = {}, onDismissDownload = {}, onClearFinishedDownloads = noop,
            onPlayDownloaded = {}, onUpdateYtDlp = noop, onBrowseYouTube = noop, onPlaySong = { _, _ -> },
            onImportAudioClick = noop, onPrepareAllOfflineClick = noop, onRemoveOfflineTrack = {}, onLikeToggle = {},
            onTrackMoreClick = {}, contentPadding = pad,
        )
    }

    @Test fun nowPlaying() = shoot("now_playing") {
        NowPlayingScreen(
            playbackState = SampleData.playback, isLiked = true, onDismiss = noop, onPlayPause = noop, onNext = noop,
            onPrevious = noop, onSeek = {}, onToggleShuffle = noop, onCycleRepeat = noop, onLikeToggle = noop,
            onAddToPlaylistClick = {}, onJumpToQueueSong = {}, onRemoveFromQueue = {}, onOpenAlbum = {}, onOpenArtist = {},
        )
    }

    private fun shoot(name: String, content: @Composable () -> Unit) {
        mutableFontScale.floatValue = 1f
        // Paused clock: infinite animations (equalizer bars, spinners) would otherwise never idle.
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, mutableFontScale.floatValue)) {
                SonoraTheme {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content() }
                }
            }
        }
        for (scale in listOf(1f, 2f)) {
            mutableFontScale.floatValue = scale
            rule.mainClock.advanceTimeBy(1_500)
            rule.waitForIdle()
            val suffix = if (scale == 1f) "" else "_font${scale.toInt()}x"
            save("$name$suffix", drawRoot())
        }
        mutableFontScale.floatValue = 1f
        rule.mainClock.advanceTimeBy(500)
        rule.waitForIdle()
        checkLabels(name)
    }

    /** Software-draws the content view; unlike captureToImage it doesn't wait for a vsync frame. */
    private fun drawRoot(): Bitmap {
        val view = rule.activity.window.decorView.findViewById<android.view.View>(android.R.id.content)
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        return bitmap
    }

    private fun save(name: String, bitmap: Bitmap) {
        File(outDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        // Small JPEG preview, printed to the CI log on request (artifact downloads aren't always reachable).
        val thumbs = File(outDir, "thumbs").apply { mkdirs() }
        val w = 360
        val h = (bitmap.height * w.toFloat() / bitmap.width).toInt()
        val small = Bitmap.createScaledBitmap(bitmap, w, h, true)
        File(thumbs, "$name.jpg").outputStream().use { small.compress(Bitmap.CompressFormat.JPEG, 72, it) }
    }

    /** Fails when a clickable node has no text or description; logs small touch targets. */
    private fun checkLabels(screen: String) {
        val density = rule.density.density
        val unlabeled = mutableListOf<String>()
        val small = mutableListOf<String>()
        fun visit(node: SemanticsNode) {
            val cfg = node.config
            if (cfg.getOrNull(SemanticsActions.OnClick) != null) {
                val label = labelOf(node)
                if (label.isBlank()) unlabeled += "node #${node.id} at ${node.boundsInRoot}"
                val w = node.touchBoundsInRoot.width / density
                val h = node.touchBoundsInRoot.height / density
                if (w < 47.5f || h < 47.5f) small += "\"${label.take(40)}\" ${w.toInt()}x${h.toInt()}dp"
            }
            node.children.forEach(::visit)
        }
        visit(rule.onRoot(useUnmergedTree = false).fetchSemanticsNode())
        reportFile.appendText(buildString {
            appendLine("== $screen ==")
            appendLine("unlabeled clickables: ${unlabeled.size}")
            unlabeled.forEach { appendLine("  $it") }
            appendLine("touch targets under 48dp: ${small.size}")
            small.forEach { appendLine("  $it") }
        })
        assertTrue("Clickable nodes without an accessible label on $screen: $unlabeled", unlabeled.isEmpty())
    }

    private fun labelOf(node: SemanticsNode): String {
        val cfg = node.config
        val parts = mutableListOf<String>()
        cfg.getOrNull(SemanticsProperties.ContentDescription)?.let { parts += it }
        cfg.getOrNull(SemanticsProperties.Text)?.let { list -> parts += list.map { it.text } }
        cfg.getOrNull(SemanticsProperties.EditableText)?.let { parts += it.text }
        cfg.getOrNull(SemanticsActions.OnClick)?.label?.let { parts += it }
        if (parts.joinToString("").isBlank()) {
            // Merged descendants may carry the label.
            node.children.forEach { parts += labelOf(it) }
        }
        return parts.joinToString(" ").trim()
    }

    private companion object {
        val mutableFontScale = androidx.compose.runtime.mutableFloatStateOf(1f)
    }
}
