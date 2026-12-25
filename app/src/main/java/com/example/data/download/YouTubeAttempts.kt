package com.example.data.download

import com.yausername.youtubedl_android.YoutubeDLException

/** One way of asking YouTube for a stream. [client] `null` means yt-dlp's own default clients. */
data class YouTubeAttempt(val client: String?, val forceIpv4: Boolean) {
    val label: String get() = (client ?: "default") + if (forceIpv4) " (IPv4)" else ""

    /** Stable form for preferences; see [parse]. */
    val key: String get() = "${client.orEmpty()}|$forceIpv4"

    companion object {
        fun parse(key: String?): YouTubeAttempt? {
            val parts = key?.split("|")?.takeIf { it.size == 2 } ?: return null
            return YouTubeAttempt(parts[0].ifEmpty { null }, parts[1].toBoolean())
        }
    }
}

data class AttemptFailure(val attempt: YouTubeAttempt, val error: String)

sealed interface AttemptResult {
    data class Success(val attempt: YouTubeAttempt) : AttemptResult
    data class Failure(val failures: List<AttemptFailure>) : AttemptResult
}

/**
 * YouTube sometimes refuses a stream (HTTP 403) for one "player client" or network route while
 * serving it for another, so a refused download is retried in a few different ways.
 */
object YouTubeAttempts {
    val DEFAULT = YouTubeAttempt(client = null, forceIpv4 = false)

    /**
     * Stream links are tied to the IP address that requested them, so phones that switch between
     * IPv6 and IPv4 can be refused: pinning IPv4 comes first. The named clients are ones yt-dlp
     * can use without a "PO token", which this app cannot generate; android_vr is a last resort.
     * Keep this list short: many requests in a row can trigger YouTube's "not a bot" check.
     */
    val FALLBACKS: List<YouTubeAttempt> = listOf(
        DEFAULT,
        YouTubeAttempt(null, forceIpv4 = true),
        YouTubeAttempt("visionos", forceIpv4 = true),
        YouTubeAttempt("tv_downgraded", forceIpv4 = true),
        YouTubeAttempt("android_vr", forceIpv4 = false),
    )

    /** What worked last time goes first, then the rest without duplicates. */
    fun order(preferred: YouTubeAttempt?): List<YouTubeAttempt> =
        (listOfNotNull(preferred) + FALLBACKS).distinct()

    /**
     * Runs [block] for each attempt until one succeeds. youtubedl-android reports a failed yt-dlp
     * run by *throwing* [YoutubeDLException] (it never returns a non-zero exit code), so that is
     * what moves on to the next attempt. Anything else, such as cancellation, propagates.
     */
    inline fun run(
        attempts: List<YouTubeAttempt>,
        block: (index: Int, attempt: YouTubeAttempt) -> Unit,
    ): AttemptResult {
        val failures = mutableListOf<AttemptFailure>()
        for ((index, attempt) in attempts.withIndex()) {
            try {
                block(index, attempt)
                return AttemptResult.Success(attempt)
            } catch (e: YoutubeDLException) {
                val error = e.message.orEmpty()
                failures += AttemptFailure(attempt, error)
                // The first error decides whether trying differently can help at all. Later ones
                // don't stop the search: one client lacking a format says nothing about the next.
                if (index == 0 && !isRetryable(error)) break
                if (NetworkErrors.isNetworkError(error)) break
            }
        }
        return AttemptResult.Failure(failures)
    }

    /** Errors where asking in a different way has a real chance of succeeding. */
    fun isRetryable(error: String?): Boolean {
        val e = error.orEmpty()
        return RETRYABLE.any { e.contains(it, ignoreCase = true) }
    }

    /** The error to show: a refusal explains more than a later attempt's "format not available". */
    fun mainError(failures: List<AttemptFailure>): String? =
        (failures.firstOrNull { "HTTP Error 403" in it.error } ?: failures.firstOrNull())?.error

    /** Plain-text report the user can copy when every attempt failed. */
    fun report(ytDlpVersion: String?, failures: List<AttemptFailure>): String = buildString {
        append("yt-dlp ").append(ytDlpVersion ?: "bundled version")
        failures.forEach { failure ->
            append("\n\n").append(failure.attempt.label).append(':')
            val lines = failure.error.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
            val useful = lines.filter { it.startsWith("ERROR") || it.startsWith("WARNING") }.ifEmpty { lines.takeLast(3) }
            useful.distinct().takeLast(6).forEach { append('\n').append(it.withoutUrlQueries().take(400)) }
        }
    }

    /** Stream URLs carry the user's IP address in their query, so it never goes in the report. */
    private fun String.withoutUrlQueries(): String = replace(Regex("(https?://[^\\s?]+)\\?\\S+"), "$1")

    /** yt-dlp may report its version as "yt-dlp 2026.12.12"; the UI adds the name itself. */
    fun cleanVersion(raw: String?): String? =
        raw?.trim()?.removePrefix("yt-dlp")?.trim()?.ifEmpty { null }

    private val RETRYABLE = listOf(
        "HTTP Error 403",
        "403: Forbidden",
        "Sign in to confirm",
        "Requested format is not available",
        "Only images are available",
        "PO Token",
        "n challenge",
        "Precondition check failed",
        "HTTP Error 400",
        "The page needs to be reloaded",
        "This content isn't available",
    )
}
