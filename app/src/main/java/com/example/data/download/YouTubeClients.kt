package com.example.data.download

/**
 * YouTube serves different stream URLs to different "player clients". yt-dlp's defaults change
 * between releases and some need a JavaScript runtime that Android doesn't have, so a yt-dlp
 * update can suddenly turn every download into "HTTP Error 403". When that happens we retry
 * with clients that work without JavaScript and remember the one that succeeded.
 */
object YouTubeClients {
    /** `null` means yt-dlp's own default. Order: most reliable without a JS runtime first. */
    val FALLBACKS: List<String?> = listOf(null, "android_vr", "ios", "tv_simply", "web_embedded", "mweb", "tv")

    /** The client that worked last time goes first, then the rest without duplicates. */
    fun attemptOrder(preferred: String?): List<String?> =
        if (preferred.isNullOrBlank()) FALLBACKS
        else (listOf(preferred) + FALLBACKS).distinct()

    fun extractorArgs(client: String): String = "youtube:player_client=$client"

    /** Errors where another player client has a real chance of succeeding. */
    fun isRetryable(error: String?): Boolean {
        val e = error.orEmpty()
        return listOf(
            "HTTP Error 403",
            "403: Forbidden",
            "Sign in to confirm",
            "Requested format is not available",
            "Only images are available",
            "po_token",
            "PO Token",
            "nsig",
            "n challenge",
            "Precondition check failed",
            "HTTP Error 400",
            "The page needs to be reloaded",
            "This content isn't available",
        ).any { e.contains(it, ignoreCase = true) }
    }

    /** yt-dlp may report its version as "yt-dlp 2026.12.12"; the UI adds the name itself. */
    fun cleanVersion(raw: String?): String? =
        raw?.trim()?.removePrefix("yt-dlp")?.trim()?.ifEmpty { null }
}
