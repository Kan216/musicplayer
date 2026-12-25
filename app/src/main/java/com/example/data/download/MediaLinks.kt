package com.example.data.download

/**
 * Pure-Kotlin helpers for recognising links that yt-dlp can download. Kept free of Android
 * classes so they can be unit-tested on the JVM.
 */
object MediaLinks {
    private val VIDEO_ID = Regex("^[A-Za-z0-9_-]{11}$")

    private val YOUTUBE_ID_PATTERNS = listOf(
        // youtube.com/watch?v=ID, music.youtube.com/watch?v=ID&list=..., m.youtube.com/watch?feature=x&v=ID
        Regex("""(?:^|[/.])youtube(?:-nocookie)?\.com/watch\?(?:[^#\s]*&)?v=([A-Za-z0-9_-]{11})""", RegexOption.IGNORE_CASE),
        // youtube.com/shorts/ID, /embed/ID, /live/ID, /v/ID
        Regex("""(?:^|[/.])youtube(?:-nocookie)?\.com/(?:shorts|embed|live|v)/([A-Za-z0-9_-]{11})""", RegexOption.IGNORE_CASE),
        // youtu.be/ID
        Regex("""(?:^|[/.])youtu\.be/([A-Za-z0-9_-]{11})""", RegexOption.IGNORE_CASE),
    )

    private val URL = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)

    /** Returns the 11-character YouTube video id contained in [text], or null. */
    fun extractYouTubeVideoId(text: String?): String? {
        val input = text?.trim().orEmpty()
        if (input.isEmpty()) return null
        if (VIDEO_ID.matches(input)) return input
        for (pattern in YOUTUBE_ID_PATTERNS) {
            pattern.find(input)?.let { return it.groupValues[1] }
        }
        return null
    }

    /** First http(s) URL in a block of shared text (e.g. "Check this out https://youtu.be/…"). */
    fun extractFirstUrl(text: String?): String? =
        text?.let { URL.find(it)?.value?.trimEnd('.', ',', ')', ']', '!', '?') }

    fun canonicalYouTubeUrl(videoId: String): String = "https://www.youtube.com/watch?v=$videoId"

    /**
     * Normalises user input into something to hand to yt-dlp. YouTube links are reduced to a
     * single-video watch URL (dropping playlist / radio parameters); other http(s) links are passed
     * through since yt-dlp supports many sites. Returns null if nothing usable was found.
     */
    fun normalize(input: String?): NormalizedLink? {
        val text = input?.trim().orEmpty()
        if (text.isEmpty()) return null
        extractYouTubeVideoId(text)?.let { id ->
            return NormalizedLink(id = id, url = canonicalYouTubeUrl(id), isYouTube = true)
        }
        val url = extractFirstUrl(text) ?: return null
        val stableId = "u" + url.lowercase().hashCode().toUInt().toString(16)
        return NormalizedLink(id = stableId, url = url, isYouTube = false)
    }

    /** "Artist - Topic" channels are YouTube Music auto-generated; strip the suffix. */
    fun cleanUploader(uploader: String?): String? =
        uploader?.trim()
            ?.removeSuffix(" - Topic")
            ?.removeSuffix("VEVO")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

    /**
     * Splits titles such as "Artist - Song (Official Video)" into artist and title, removing common
     * video-only decorations. Returns the cleaned title and an artist if one was found.
     */
    fun splitTitle(rawTitle: String): Pair<String, String?> {
        var title = rawTitle.trim()
        val noise = Regex(
            """\s*[(\[](?:official\s*(?:music\s*)?(?:video|audio|lyric(?:s)?\s*video|visuali[sz]er)|lyrics?|audio|hd|hq|4k|mv)[)\]]""",
            RegexOption.IGNORE_CASE,
        )
        title = title.replace(noise, "").trim()
        val parts = title.split(" - ", " – ", " — ", limit = 2)
        return if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
            parts[1].trim() to parts[0].trim()
        } else {
            title to null
        }
    }
}

data class NormalizedLink(
    /** Video id for YouTube links, otherwise a stable hash of the URL. */
    val id: String,
    val url: String,
    val isYouTube: Boolean,
)
