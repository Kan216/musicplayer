package com.example.data.download

import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipInputStream

/**
 * Reads the version out of the installed yt-dlp file itself.
 *
 * youtubedl-android only remembers the version it last installed in preferences. Android's backup
 * can restore those preferences after a reinstall without the file (which lives in the no-backup
 * folder), leaving a year-old bundled yt-dlp that is recorded as current and never updates.
 */
object YtDlpBinary {
    private const val VERSION_ENTRY = "yt_dlp/version.py"
    private val VERSION = Regex("""__version__\s*=\s*['"]([^'"]+)['"]""")
    private const val MAX_AGE_DAYS = 90L

    /** The version inside [file], or null if it can't be read. */
    fun readVersion(file: File): String? = runCatching {
        // yt-dlp is a zip with a "#!python" line in front; skip to the first zip entry.
        val bytes = file.readBytes()
        val start = zipStart(bytes) ?: return@runCatching null
        ZipInputStream(ByteArrayInputStream(bytes, start, bytes.size - start)).use { zip ->
            generateSequence { zip.nextEntry }
                .firstOrNull { it.name == VERSION_ENTRY }
                ?.let { VERSION.find(zip.readBytes().decodeToString())?.groupValues?.get(1) }
        }
    }.getOrNull()

    /** True when the installed file is older than what the preferences claim was installed. */
    fun isOlderThanRecorded(installed: String?, recorded: String?): Boolean {
        val installedDate = releaseDate(installed) ?: return false
        val recordedDate = releaseDate(recorded) ?: return false
        return installedDate < recordedDate
    }

    /** Same threshold at which yt-dlp itself starts warning about its age. */
    fun isOutdated(installed: String?, today: String): Boolean {
        val released = releaseDate(installed) ?: return false
        val now = releaseDate(today) ?: return false
        return now - released > MAX_AGE_DAYS
    }

    /** yt-dlp versions are release dates ("2026.12.12"); returned as a day number. */
    private fun releaseDate(version: String?): Long? {
        val (y, m, d) = Regex("""(\d{4})\.(\d{1,2})\.(\d{1,2})""").find(version.orEmpty())?.destructured ?: return null
        return dayNumber(y.toLong(), m.toLong(), d.toLong())
    }

    /** Days since a fixed epoch, without java.time (minSdk 24 lacks it). */
    private fun dayNumber(year: Long, month: Long, day: Long): Long {
        val y = if (month <= 2) year - 1 else year
        val m = if (month <= 2) month + 9 else month - 3
        return 365 * y + y / 4 - y / 100 + y / 400 + (153 * m + 2) / 5 + day
    }

    private fun zipStart(bytes: ByteArray): Int? =
        (0..minOf(bytes.size - 4, 1024)).firstOrNull {
            bytes[it] == 'P'.code.toByte() && bytes[it + 1] == 'K'.code.toByte() &&
                bytes[it + 2] == 3.toByte() && bytes[it + 3] == 4.toByte()
        }
}
