package com.example

import com.example.data.download.NetworkErrors
import com.yausername.youtubedl_android.YoutubeDLException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkErrorsTest {
    private val noDns = "ERROR: [youtube] gset79KMmt0: Unable to download API page: [Errno 7] No address associated " +
        "with hostname (caused by TransportError('[Errno 7] No address associated with hostname'))"

    @Test
    fun `lost internet is recognised, refusals and recovered warnings are not`() {
        assertTrue(NetworkErrors.isNetworkError(noDns))
        assertFalse(NetworkErrors.isNetworkError("ERROR: unable to download video data: HTTP Error 403: Forbidden"))
        assertFalse(NetworkErrors.isNetworkError("WARNING: timed out, retrying\nERROR: HTTP Error 403: Forbidden"))
        assertFalse(NetworkErrors.isNetworkError(null))
    }

    @Test
    fun `waits and tries again until the internet is back`() {
        val waits = mutableListOf<Int>()
        var runs = 0
        val result = NetworkErrors.retrying(3, { waits += it }) {
            if (++runs < 3) throw YoutubeDLException(noDns)
            "done"
        }
        assertEquals("done", result)
        assertEquals(listOf(1, 2), waits)
    }

    @Test
    fun `gives up after the limit and passes other errors straight through`() {
        var runs = 0
        assertThrows(YoutubeDLException::class.java) {
            NetworkErrors.retrying(3, {}) { runs++; throw YoutubeDLException(noDns) }
        }
        assertEquals(4, runs)
        runs = 0
        assertThrows(YoutubeDLException::class.java) {
            NetworkErrors.retrying(3, {}) { runs++; throw YoutubeDLException("ERROR: HTTP Error 403") }
        }
        assertEquals(1, runs)
    }
}
