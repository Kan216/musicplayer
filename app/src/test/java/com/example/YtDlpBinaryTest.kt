package com.example

import com.example.data.download.YtDlpBinary
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YtDlpBinaryTest {
    @Test
    fun `reads the version from a zip with a python line in front`() {
        val file = File.createTempFile("yt-dlp", null)
        file.outputStream().use { out ->
            out.write("#!/usr/bin/env python3\n".toByteArray())
            ZipOutputStream(out).use { zip ->
                listOf("__main__.py" to "x", "yt_dlp/version.py" to "# auto\n__version__ = '2025.11.12'\n").forEach { (name, text) ->
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(text.toByteArray())
                }
            }
        }
        assertEquals("2025.11.12", YtDlpBinary.readVersion(file))
        file.delete()
        assertNull(YtDlpBinary.readVersion(file))
    }

    @Test
    fun `detects a restored version record that the file does not match`() {
        assertTrue(YtDlpBinary.isOlderThanRecorded("2025.11.12", "yt-dlp 2026.12.12"))
        assertFalse(YtDlpBinary.isOlderThanRecorded("2026.12.12", "2026.12.12"))
        assertFalse(YtDlpBinary.isOlderThanRecorded("2025.11.12", null))
        assertFalse(YtDlpBinary.isOlderThanRecorded(null, "2026.12.12"))
    }

    @Test
    fun `outdated means more than 90 days old`() {
        assertTrue(YtDlpBinary.isOutdated("2025.11.12", today = "2026.12.24"))
        assertFalse(YtDlpBinary.isOutdated("2026.12.12", today = "2027.01.24"))
        assertFalse(YtDlpBinary.isOutdated("2025.12.31", today = "2026.03.31"))
        assertTrue(YtDlpBinary.isOutdated("2025.12.31", today = "2026.04.01"))
        assertFalse(YtDlpBinary.isOutdated(null, today = "2026.12.24"))
    }
}
