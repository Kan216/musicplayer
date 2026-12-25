package com.example

import com.example.data.download.AttemptResult
import com.example.data.download.YouTubeAttempt
import com.example.data.download.YouTubeAttempts
import com.yausername.youtubedl_android.YoutubeDLException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeAttemptsTest {
    private val refused = "ERROR: unable to download video data: HTTP Error 403: Forbidden"

    @Test
    fun `a thrown 403 moves on to the next attempt`() {
        val tried = mutableListOf<YouTubeAttempt>()
        val result = YouTubeAttempts.run(YouTubeAttempts.FALLBACKS) { _, attempt ->
            tried += attempt
            if (tried.size < 3) throw YoutubeDLException(refused)
        }
        assertEquals(YouTubeAttempts.FALLBACKS.take(3), tried)
        assertEquals(AttemptResult.Success(YouTubeAttempts.FALLBACKS[2]), result)
    }

    @Test
    fun `every attempt runs when all fail, even if a later error differs`() {
        var count = 0
        val result = YouTubeAttempts.run(YouTubeAttempts.FALLBACKS) { index, _ ->
            count++
            throw YoutubeDLException(if (index == 0) refused else "ERROR: something else")
        } as AttemptResult.Failure
        assertEquals(YouTubeAttempts.FALLBACKS.size, count)
        assertEquals(refused, YouTubeAttempts.mainError(result.failures))
    }

    @Test
    fun `a missing video is not retried`() {
        var count = 0
        YouTubeAttempts.run(YouTubeAttempts.FALLBACKS) { _, _ ->
            count++
            throw YoutubeDLException("ERROR: [youtube] x: Video unavailable")
        }
        assertEquals(1, count)
    }

    @Test
    fun `cancellation is not swallowed`() {
        assertThrows(InterruptedException::class.java) {
            YouTubeAttempts.run(YouTubeAttempts.FALLBACKS) { _, _ -> throw InterruptedException() }
        }
    }

    @Test
    fun `remembered attempt goes first and survives storage`() {
        val preferred = YouTubeAttempt("visionos", forceIpv4 = true)
        assertEquals(preferred, YouTubeAttempt.parse(preferred.key))
        assertEquals(YouTubeAttempts.DEFAULT, YouTubeAttempt.parse(YouTubeAttempts.DEFAULT.key))
        assertNull(YouTubeAttempt.parse(null))
        val order = YouTubeAttempts.order(preferred)
        assertEquals(preferred, order.first())
        assertEquals(YouTubeAttempts.FALLBACKS.size, order.size)
    }

    @Test
    fun `report names each attempt and hides url queries`() {
        val failure = YouTubeAttempts.run(listOf(YouTubeAttempts.DEFAULT)) { _, _ ->
            throw YoutubeDLException("noise\nWARNING: bad https://x.googlevideo.com/v?ip=1.2.3.4&k=1 end\n$refused")
        } as AttemptResult.Failure
        val report = YouTubeAttempts.report("2026.12.12", failure.failures)
        assertTrue(report.startsWith("yt-dlp 2026.12.12"))
        assertTrue("default:" in report && refused in report)
        assertFalse("1.2.3.4" in report)
        assertFalse("noise" in report)
    }

    @Test
    fun `version prefix is stripped`() {
        assertEquals("2026.12.12", YouTubeAttempts.cleanVersion("yt-dlp 2026.12.12"))
        assertEquals("2026.12.12", YouTubeAttempts.cleanVersion("2026.12.12"))
        assertNull(YouTubeAttempts.cleanVersion(" "))
    }
}
