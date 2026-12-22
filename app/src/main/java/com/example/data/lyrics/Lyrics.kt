package com.example.data.lyrics

/** One lyric line; [timeMs] is null when the source has no timestamps. */
data class LyricLine(val text: String, val timeMs: Long?)

data class ParsedLyrics(val lines: List<LyricLine>, val isSynced: Boolean) {
    val isEmpty: Boolean get() = lines.isEmpty()

    /**
     * Index of the line being sung at [positionMs]. Synced lyrics use their timestamps; plain
     * lyrics fall back to an even spread over [durationMs] (labelled "approximate" in the UI).
     */
    fun activeIndex(positionMs: Long, durationMs: Long): Int {
        if (lines.isEmpty()) return -1
        if (isSynced) {
            var idx = -1
            for (i in lines.indices) {
                val t = lines[i].timeMs ?: continue
                if (t <= positionMs) idx = i else break
            }
            return idx
        }
        if (durationMs <= 0L) return 0
        val fraction = (positionMs.toFloat() / durationMs).coerceIn(0f, 0.9999f)
        return (fraction * lines.size).toInt().coerceIn(0, lines.lastIndex)
    }

    /** Where tapping [index] should seek to. */
    fun seekTimeFor(index: Int, durationMs: Long): Long {
        val line = lines.getOrNull(index) ?: return 0L
        line.timeMs?.let { return it }
        if (lines.isEmpty() || durationMs <= 0L) return 0L
        return (index.toFloat() / lines.size * durationMs).toLong()
    }
}

/**
 * Parses LRC (`[mm:ss.xx] text`, several stamps per line allowed, `[offset:+/-ms]` honoured,
 * ID tags like `[ar:...]` skipped). Text without any timestamps is returned as plain lyrics.
 */
object LrcParser {
    private val stamp = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val idTag = Regex("""^\[([a-zA-Z#]+):(.*)]\s*$""")

    fun parse(raw: String?): ParsedLyrics {
        if (raw.isNullOrBlank()) return ParsedLyrics(emptyList(), isSynced = false)
        var offsetMs = 0L
        val timed = mutableListOf<LyricLine>()
        val plain = mutableListOf<LyricLine>()
        for (rawLine in raw.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            val stamps = stamp.findAll(line).toList()
            if (stamps.isEmpty() || stamps.first().range.first != 0) {
                val tag = idTag.matchEntire(line)
                if (tag != null) {
                    if (tag.groupValues[1].equals("offset", ignoreCase = true)) {
                        offsetMs = tag.groupValues[2].trim().toLongOrNull() ?: 0L
                    }
                    continue
                }
                plain += LyricLine(line, null)
                continue
            }
            // Leading run of timestamps, then the text.
            var end = 0
            val times = mutableListOf<Long>()
            for (m in stamps) {
                if (m.range.first != end) break
                val min = m.groupValues[1].toLong()
                val sec = m.groupValues[2].toLong()
                val fracStr = m.groupValues[3]
                val frac = when (fracStr.length) {
                    0 -> 0L
                    1 -> fracStr.toLong() * 100
                    2 -> fracStr.toLong() * 10
                    else -> fracStr.toLong()
                }
                times += min * 60_000 + sec * 1000 + frac
                end = m.range.last + 1
            }
            val text = line.substring(end).trim()
            times.forEach { timed += LyricLine(text.ifEmpty { "♪" }, it) }
        }
        if (timed.isEmpty()) return ParsedLyrics(plain, isSynced = false)
        // LRC offset: positive values make lyrics appear sooner.
        val sorted = timed.map { it.copy(timeMs = (it.timeMs!! - offsetMs).coerceAtLeast(0L)) }
            .sortedBy { it.timeMs }
        return ParsedLyrics(sorted, isSynced = true)
    }
}
