package com.example.data.download

import com.yausername.youtubedl_android.YoutubeDLException

/** Recognises "the phone had no working internet" failures, which are worth waiting out. */
object NetworkErrors {
    private val PATTERNS = listOf(
        "No address associated with hostname",
        "Name or service not known",
        "Temporary failure in name resolution",
        "Failed to resolve",
        "Unable to resolve host",
        "Network is unreachable",
        "Network unreachable",
        "No route to host",
        "Software caused connection abort",
        "Connection reset by peer",
        "Connection aborted",
        "timed out",
    )

    fun isNetworkError(error: String?): Boolean {
        // Only the final ERROR line counts: warnings can mention hiccups yt-dlp recovered from.
        val lines = error.orEmpty().lines()
        val relevant = lines.lastOrNull { it.trim().startsWith("ERROR") } ?: error.orEmpty()
        return PATTERNS.any { relevant.contains(it, ignoreCase = true) }
    }

    /** Runs [block], calling [waitForNetwork] and trying again when it fails for lack of internet. */
    inline fun <T> retrying(maxRetries: Int, waitForNetwork: (retry: Int) -> Unit, block: () -> T): T {
        var retry = 0
        while (true) {
            try {
                return block()
            } catch (e: YoutubeDLException) {
                if (retry >= maxRetries || !isNetworkError(e.message)) throw e
                retry++
                waitForNetwork(retry)
            }
        }
    }
}
