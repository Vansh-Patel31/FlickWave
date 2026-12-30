package com.flick.flickwave.core.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {

    @Test
    fun `parses centisecond millisecond and plain minute-second timestamps`() {
        val raw = """
            [00:12.34]First line
            [01:05.678]Second line
            [02:10]Third line
        """.trimIndent()

        val lines = LrcParser.parse(raw)
        assertEquals(3, lines.size)
        assertEquals(12_340L, lines[0].timestampMs)
        assertEquals("First line", lines[0].text)
        assertEquals(65_678L, lines[1].timestampMs)
        assertEquals(130_000L, lines[2].timestampMs)
    }

    @Test
    fun `expands multi-timestamp chorus line and sorts chronologically`() {
        val raw = """
            [01:00.00][00:15.50]Repeated chorus
            [00:30.00]Verse line
        """.trimIndent()

        val lines = LrcParser.parse(raw)
        assertEquals(3, lines.size)
        assertEquals(15_500L, lines[0].timestampMs)
        assertEquals("Repeated chorus", lines[0].text)
        assertEquals(30_000L, lines[1].timestampMs)
        assertEquals(60_000L, lines[2].timestampMs)
        assertEquals("Repeated chorus", lines[2].text)
    }

    @Test
    fun `applies positive and negative offset tags and strips metadata`() {
        val raw = """
            [ti:Sample Song]
            [ar:Sample Artist]
            [offset:500]
            [00:01.00]Shifted earlier
            [00:00.20]Clamped to zero
        """.trimIndent()

        val lines = LrcParser.parse(raw)
        assertEquals(2, lines.size)
        assertEquals(0L, lines[0].timestampMs)
        assertEquals("Clamped to zero", lines[0].text)
        assertEquals(500L, lines[1].timestampMs)
        assertEquals("Shifted earlier", lines[1].text)
    }

    @Test
    fun `handles empty null and corrupt lines safely`() {
        assertTrue(LrcParser.parse(null).isEmpty())
        assertTrue(LrcParser.parse("   \n\n  ").isEmpty())
        assertTrue(LrcParser.parse("[ar:Only Metadata]\nnot a lyric line\n[00:05.00]").isEmpty())
    }

    @Test
    fun `findActiveLineIndex handles boundaries accurately`() {
        val lines = LrcParser.parse(
            """
            [00:10.00]Line 0
            [00:20.00]Line 1
            [00:35.00]Line 2
            """.trimIndent(),
        )
        assertEquals(-1, LrcParser.findActiveLineIndex(lines, 0L))
        assertEquals(-1, LrcParser.findActiveLineIndex(lines, 9_999L))
        assertEquals(0, LrcParser.findActiveLineIndex(lines, 10_000L))
        assertEquals(0, LrcParser.findActiveLineIndex(lines, 19_999L))
        assertEquals(1, LrcParser.findActiveLineIndex(lines, 20_000L))
        assertEquals(2, LrcParser.findActiveLineIndex(lines, 99_000L))
    }
}
