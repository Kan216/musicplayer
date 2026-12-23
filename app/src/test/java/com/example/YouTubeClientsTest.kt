package com.example

import com.example.data.download.YouTubeClients
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeClientsTest {
    @Test
    fun `remembered client is tried first without duplicates`() {
        val order = YouTubeClients.attemptOrder("ios")
        assertEquals("ios", order.first())
        assertEquals(order.size, order.distinct().size)
        assertTrue(null in order)
        assertEquals(YouTubeClients.FALLBACKS, YouTubeClients.attemptOrder(null))
    }

    @Test
    fun `403 and sign-in errors are retryable, missing videos are not`() {
        assertTrue(YouTubeClients.isRetryable("ERROR: unable to download video data: HTTP Error 403: Forbidden"))
        assertTrue(YouTubeClients.isRetryable("ERROR: [youtube] x: Sign in to confirm you're not a bot"))
        assertTrue(YouTubeClients.isRetryable("ERROR: [youtube] x: Requested format is not available"))
        assertFalse(YouTubeClients.isRetryable("ERROR: [youtube] x: Video unavailable"))
        assertFalse(YouTubeClients.isRetryable(null))
    }

    @Test
    fun `version prefix is stripped`() {
        assertEquals("2026.12.12", YouTubeClients.cleanVersion("yt-dlp 2026.12.12"))
        assertEquals("2026.12.12", YouTubeClients.cleanVersion("2026.12.12"))
        assertNull(YouTubeClients.cleanVersion(" "))
    }
}
