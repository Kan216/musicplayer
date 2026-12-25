package com.example

import com.example.data.lyrics.LrcParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {
    @Test
    fun `parses timestamps, id tags, multi-stamps and offset`() {
        val lrc = """
            [ar:Kael Voss]
            [offset:500]
            [00:05.00]City lights below
            [00:12.5]Engine hum
            [00:20.123][01:02.00]Chorus
        """.trimIndent()
        val p = LrcParser.parse(lrc)
        assertTrue(p.isSynced)
        assertEquals(listOf("City lights below", "Engine hum", "Chorus", "Chorus"), p.lines.map { it.text })
        assertEquals(listOf(4_500L, 12_000L, 19_623L, 61_500L), p.lines.map { it.timeMs })
    }

    @Test
    fun `active line follows timestamps`() {
        val p = LrcParser.parse("[00:05.00]a\n[00:10.00]b\n[00:20.00]c")
        assertEquals(-1, p.activeIndex(1_000, 60_000))
        assertEquals(0, p.activeIndex(5_000, 60_000))
        assertEquals(1, p.activeIndex(19_999, 60_000))
        assertEquals(2, p.activeIndex(50_000, 60_000))
        assertEquals(10_000L, p.seekTimeFor(1, 60_000))
    }

    @Test
    fun `plain text stays unsynced with an even spread`() {
        val p = LrcParser.parse("one\ntwo\n\nthree\nfour")
        assertFalse(p.isSynced)
        assertEquals(4, p.lines.size)
        assertNull(p.lines[0].timeMs)
        assertEquals(2, p.activeIndex(30_000, 60_000))
        assertEquals(15_000L, p.seekTimeFor(1, 60_000))
        assertTrue(LrcParser.parse("  ").isEmpty)
    }
}
